package com.blackstuka.ems.task;

import com.blackstuka.ems.entity.AttendanceSummary;
import com.blackstuka.ems.entity.Leave;
import com.blackstuka.ems.entity.User;
import com.blackstuka.ems.repository.AttendanceSummaryRepository;
import com.blackstuka.ems.repository.LeaveRepository;
import com.blackstuka.ems.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
@EnableScheduling
@RequiredArgsConstructor
public class AttendanceTask {

    private final UserRepository userRepository;

    private final AttendanceSummaryRepository summaryRepository;

    private final LeaveRepository leaveRepository;

    /**
     * 每日深夜 23:55 执行自动对账结算
     */
    @Scheduled(cron = "0 55 23 * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void dailyAttendanceSettlement() {
        System.out.println(">>> 开启每日考勤与请假自动对账任务...");
        LocalDate today = LocalDate.now();
        // 取今天中午的时间点来判定是否处于请假状态（通常请假包含这一刻即视为当天请假）
        LocalDateTime noonTime = today.atTime(12, 0, 0);

        // 1. 获取所有在职员工
        List<User> activeUsers = userRepository.findAll((root, query, cb) ->
                cb.equal(root.get("status"), 1)
        );

        for (User user : activeUsers) {
            // 2. 检查当日汇总记录
            AttendanceSummary summary = summaryRepository.findByUserIdAndAttendanceDate(user.getUserId(), today);

            if (summary == null) {
                // === 情况 A: 全天无打卡记录 ===

                // 3. 去请假表检查是否有已通过的假条
                List<Leave> approvedLeaves = leaveRepository.findApprovedLeaveByTime(user.getUserId(), noonTime);

                AttendanceSummary autoRecord = new AttendanceSummary();
                autoRecord.setUserId(user.getUserId());
                autoRecord.setAttendanceDate(today);
//                autoRecord.setRuleStartTime(LocalTime.of(9, 0));
//                autoRecord.setRuleEndTime(LocalTime.of(18, 0));

                if (!approvedLeaves.isEmpty()) {
                    // 有假条 -> 状态标记为 6 (请假)
                    System.out.println("   [对账] 员工: " + user.getRealName() + " 今日请假，自动登记。");
                    autoRecord.setStatus(6);
                } else {
                    // 无假条 -> 状态标记为 4 (缺勤)
                    System.out.println("   [对账] 员工: " + user.getRealName() + " 今日无故缺勤，自动标记。");
                    autoRecord.setStatus(4);
                }
                summaryRepository.save(autoRecord);

            } else if (summary.getLastPunchTime() == null) {
                // === 情况 B: 有签到但没签退 ===

                // 检查下午是否请假了（比如请了半天假）
                List<Leave> pmLeaves = leaveRepository.findApprovedLeaveByTime(user.getUserId(), today.atTime(16, 0, 0));

                if (!pmLeaves.isEmpty()) {
                    // 如果下午有假条，我们可以把状态维持在 0 或 1，而不是异常
                    System.out.println("   [对账] 员工: " + user.getRealName() + " 下午请假，忽略未签退异常。");
                } else {
                    // 确实没签退
                    System.out.println("   [对账] 员工: " + user.getRealName() + " 忘记下班打卡，标记为异常。");
                    summary.setStatus(5); // 5: 异常(未签退)
                    summaryRepository.save(summary);
                }
            }
        }
        System.out.println(">>> 每日考勤对账结算任务完成！");
    }
}