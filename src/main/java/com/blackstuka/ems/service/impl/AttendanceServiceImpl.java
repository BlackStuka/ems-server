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
        newLog.setPunchImage(FileUtil.saveBase64Image(base64Image));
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