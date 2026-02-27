package com.blackstuka.ems.service.impl;

import com.blackstuka.ems.entity.AttendanceSummary;
import com.blackstuka.ems.entity.Leave;
import com.blackstuka.ems.entity.Salary;
import com.blackstuka.ems.entity.User;
import com.blackstuka.ems.repository.AttendanceSummaryRepository;
import com.blackstuka.ems.repository.LeaveRepository;
import com.blackstuka.ems.repository.SalaryRepository;
import com.blackstuka.ems.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class SalaryServiceImpl {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AttendanceSummaryRepository summaryRepository;
    @Autowired
    private LeaveRepository leaveRepository;
    @Autowired
    private SalaryRepository salaryRepository;

    // 法定月计薪天数
    private static final BigDecimal WORK_DAYS_PER_MONTH = new BigDecimal("21.75");

    /**
     * 一键生成指定月份的薪资账单
     * @param month 格式: "2026-02"
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateMonthlySalary(String month) {
        // 1. 获取所有在职员工
        List<User> users = userRepository.findAll((root, query, cb) -> cb.equal(root.get("status"), 1));

        for (User user : users) {
            // 如果基本工资没设置，默认给 8000
            BigDecimal baseSalary = user.getBaseSalary() != null ? user.getBaseSalary() : new BigDecimal("8000.00");
            
            // 计算标准日薪
            BigDecimal dailyWage = baseSalary.divide(WORK_DAYS_PER_MONTH, 2, RoundingMode.HALF_UP);

            // 扣款累计
            BigDecimal lateDeduction = BigDecimal.ZERO;
            BigDecimal absentDeduction = BigDecimal.ZERO;
            BigDecimal leaveDeduction = BigDecimal.ZERO;

            // 2. 拿到该员工当月的所有考勤汇总
            List<AttendanceSummary> summaries = summaryRepository.findByUserIdAndMonth(user.getUserId(), month);

            for (AttendanceSummary summary : summaries) {
                int status = summary.getStatus();
                
                // 状态 1:迟到, 2:早退 -> 扣50
                if (status == 1 || status == 2) {
                    lateDeduction = lateDeduction.add(new BigDecimal("50.00"));
                } 
                // 状态 3:迟到+早退 -> 扣100
                else if (status == 3) {
                    lateDeduction = lateDeduction.add(new BigDecimal("100.00"));
                } 
                // 状态 4:旷工 -> 扣一天工资
                else if (status == 4) {
                    absentDeduction = absentDeduction.add(dailyWage);
                } 
                // 状态 6:请假 -> 需要去请假表查是什么类型的假
                else if (status == 6) {
                    // 取中午 12 点作为当天的检测点
                    List<Leave> leaves = leaveRepository.findApprovedLeaveByTime(
                            user.getUserId(), 
                            summary.getAttendanceDate().atTime(12, 0, 0)
                    );
                    
                    if (!leaves.isEmpty()) {
                        Leave leave = leaves.get(0);
                        if (leave.getType() == 1) {
                            // 事假：扣 100% 日薪
                            leaveDeduction = leaveDeduction.add(dailyWage);
                        } else if (leave.getType() == 2) {
                            // 病假：扣 40% 日薪
                            leaveDeduction = leaveDeduction.add(dailyWage.multiply(new BigDecimal("0.4")));
                        }
                        // 年假 (type=3) 不扣钱
                    }
                }
            }

            // 3. 计算最终工资
            BigDecimal totalDeduction = lateDeduction.add(absentDeduction).add(leaveDeduction);
            BigDecimal actualSalary = baseSalary.subtract(totalDeduction);
            
            // 如果扣成负数，保底为 0
            if (actualSalary.compareTo(BigDecimal.ZERO) < 0) {
                actualSalary = BigDecimal.ZERO;
            }

            // 4. 保存或更新薪资单
            Salary salaryRecord = salaryRepository.findByUserIdAndMonth(user.getUserId(), month);
            if (salaryRecord == null) {
                salaryRecord = new Salary();
                salaryRecord.setUserId(user.getUserId());
                salaryRecord.setMonth(month);
            }
            
            // 只有处于“未发放”状态的工资单才允许重新计算覆盖
            if (salaryRecord.getStatus() == null || salaryRecord.getStatus() == 0) {
                salaryRecord.setBaseSalary(baseSalary);
                salaryRecord.setLateDeduction(lateDeduction);
                salaryRecord.setAbsentDeduction(absentDeduction);
                salaryRecord.setLeaveDeduction(leaveDeduction);
                salaryRecord.setActualSalary(actualSalary);
                salaryRepository.save(salaryRecord);
            }
        }
    }

    /**
     * 查询某个月的全公司薪资单
     */
    public List<Salary> getSalaryByMonth(String month) {
        return salaryRepository.findByMonthOrderByCreateTimeDesc(month);
    }

    /**
     * 发放工资（锁定账单）
     */
    @Transactional(rollbackFor = Exception.class)
    public void issueSalary(Integer salaryId) {
        Salary salary = salaryRepository.findById(salaryId)
                .orElseThrow(() -> new RuntimeException("薪资单不存在"));

        if (salary.getStatus() == 1) {
            throw new RuntimeException("该薪资单已发放，请勿重复操作");
        }

        salary.setStatus(1); // 1: 已发放
        salaryRepository.save(salary);
    }

    // 获取我的工资条
    public List<Salary> getMySalaryHistory(Integer userId) {
        return salaryRepository.findByUserIdOrderByMonthDesc(userId);
    }
}