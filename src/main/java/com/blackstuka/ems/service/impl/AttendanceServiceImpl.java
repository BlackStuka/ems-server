package com.blackstuka.ems.service.impl;

import com.blackstuka.ems.entity.AttendanceLog;
import com.blackstuka.ems.entity.AttendanceSummary;
import com.blackstuka.ems.entity.User;
import com.blackstuka.ems.repository.AttendanceLogRepository;
import com.blackstuka.ems.repository.AttendanceSummaryRepository;
import com.blackstuka.ems.repository.UserRepository;
import com.blackstuka.ems.service.AttendanceService;
import com.blackstuka.ems.utils.FaceMatchUtil;
import com.blackstuka.ems.utils.FileUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceLogRepository logRepository;

    private final AttendanceSummaryRepository summaryRepository;

    private final UserRepository userRepository;

    private final RestTemplate restTemplate;

    private static final String PY_URL = "http://localhost:8001/extract_feature";

    // 公司规定的上下班时间
    private static final LocalTime RULE_START = LocalTime.of(9, 0, 0);
    private static final LocalTime RULE_END = LocalTime.of(18, 0, 0);

    @Override
    public List<AttendanceSummary> findByUserIdAndMonth(Integer userId, String month) {
        return summaryRepository.findByUserIdAndMonth(userId, month);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void manualPunch(Integer userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalTime currentTime = now.toLocalTime();

        // 1. [可选] 防抖校验：查询今天最近一次打卡时间，限制3分钟内不能重复打卡
        // (你可以复用之前写好的人脸防抖逻辑代码)

        // 2. 插入打卡流水日志
        AttendanceLog newLog = new AttendanceLog();
        newLog.setUserId(userId);
        newLog.setPunchTime(now);
        newLog.setDeviceInfo("网页端手动打卡"); // ★ 重点审计标识
        newLog.setPunchImage(""); // 手动打卡没有抓拍照片，留空即可
        logRepository.save(newLog);

        // 3. 更新或插入今日的考勤汇总表 (sys_attendance_summary)
        AttendanceSummary summary = summaryRepository.findByUserIdAndAttendanceDate(userId, today);

        // ★ 定义公司的标准上下班时间
        LocalTime workStart = LocalTime.of(9, 0);  // 09:00 上班
        LocalTime workEnd = LocalTime.of(18, 0);   // 18:00 下班

        if (summary == null) {
            // 【场景一：今天第一次打卡 (上班签到)】
            summary = new AttendanceSummary();
            summary.setUserId(userId);
            summary.setAttendanceDate(today);
            summary.setFirstPunchTime(currentTime);

            // 判定是否迟到：如果当前时间晚于 09:00，就是迟到(1)，否则正常(0)
            if (currentTime.isAfter(workStart)) {
                summary.setStatus(1); // 迟到
            } else {
                summary.setStatus(0); // 正常
            }

        } else {
            // 【场景二：今天第二次或第N次打卡 (下班签退)】
            summary.setLastPunchTime(currentTime);

            // ★ 核心逻辑：结合早上签到时间和现在的签退时间，综合判定状态
            boolean isLate = summary.getFirstPunchTime().isAfter(workStart); // 早上是否迟到
            boolean isEarly = currentTime.isBefore(workEnd);                 // 现在是否早退

            if (isLate && isEarly) {
                summary.setStatus(3); // 迟到 + 早退
            } else if (isLate) {
                summary.setStatus(1); // 只有迟到
            } else if (isEarly) {
                summary.setStatus(2); // 只有早退
            } else {
                summary.setStatus(0); // 完美的一天，正常
            }
        }

        summaryRepository.save(summary);
    }

    @Override
    public boolean checkInByFace(String captureImageBase64) {
        // 1. 调用 Python 提取特征
        List<Double> currentFeature = getFeatureFromPython(captureImageBase64);
        if (currentFeature == null) return false;

        // 2. 查库比对所有在职且有人脸的员工
        List<User> users = userRepository.findAll((root, query, cb) ->
                cb.and(cb.equal(root.get("status"), 1), cb.isNotNull(root.get("faceFeature")))
        );

        User matchedUser = null;
        double maxScore = 0.0;

        for (User user : users) {
            List<Double> dbFeature = FaceMatchUtil.parseFeature(user.getFaceFeature());
            double score = FaceMatchUtil.cosineSimilarity(currentFeature, dbFeature);
            if (score > maxScore) {
                maxScore = score;
                matchedUser = user;
            }
        }

        // 3. 判断是否匹配成功 (阈值 0.6)
        if (matchedUser != null && maxScore > 0.60) {
            handlePunchLogic(matchedUser, captureImageBase64);
            return true;
        }

        return false;
    }

    /**
     * 核心打卡保存逻辑 (流水 + 汇总)
     */
    private void handlePunchLogic(User user, String base64Image) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalTime time = now.toLocalTime();

        // 1. 先保存流水（这是证据，必须先拿住）
        AttendanceLog newLog = new AttendanceLog();
        newLog.setUserId(user.getUserId());
        newLog.setPunchTime(now);
        newLog.setDeviceInfo("前台大屏考勤机");
        newLog.setPunchImage(FileUtil.saveAttendanceLog(base64Image));
        logRepository.save(newLog);
        System.out.println("Step 1: 流水记录已存入 ID=" + newLog.getId());

        // 2. 防抖检查
        // 注意：我们要找的是“上一次”打卡，所以要排除掉刚刚存进去的这一条
        // 这里我们改用逻辑：查询今天该用户是否已经有了汇总记录
        AttendanceSummary summary = summaryRepository.findByUserIdAndAttendanceDate(user.getUserId(), today);

        if (summary != null && summary.getLastPunchTime() != null) {
            long minutesBetween = Duration.between(summary.getUpdateTime(), now).toMinutes();
            if (minutesBetween < 1) { // 调试阶段建议设为 1 分钟或者直接注释掉
                System.out.println("Step 2: 触发防抖，跳过汇总更新。间隔：" + minutesBetween);
                return;
            }
        }

        // 3. 更新汇总
        System.out.println("Step 3: 开始更新汇总表...");
        if (summary == null) {
            System.out.println("-> 创建今日首条汇总");
            summary = new AttendanceSummary();
            summary.setUserId(user.getUserId());
            summary.setAttendanceDate(today);
//            summary.setRuleStartTime(RULE_START);
//            summary.setRuleEndTime(RULE_END);
            summary.setFirstPunchTime(time);
            summary.setStatus(time.isAfter(RULE_START) ? 1 : 0);
        } else {
            System.out.println("-> 更新今日末次签退");
            summary.setLastPunchTime(time);
            // ... 状态判断逻辑保持不变 ...
        }

        AttendanceSummary savedSummary = summaryRepository.save(summary);
        System.out.println("Step 4: 汇总表保存成功，ID=" + savedSummary.getId());
    }

    /**
     * 辅助方法：调用 Python
     */
    @SuppressWarnings("unchecked")
    private List<Double> getFeatureFromPython(String base64) {
        try {
            Map<String, String> request = new HashMap<>();
            request.put("image_base64", base64);
            ResponseEntity<Map> response = restTemplate.postForEntity(PY_URL, request, Map.class);
            Map body = response.getBody();
            if (body != null && (Integer) body.get("code") == 200) {
                return (List<Double>) body.get("data");
            }
        } catch (Exception e) {
            System.err.println("调用 Python AI 微服务失败：" + e.getMessage());
        }
        return null;
    }
}