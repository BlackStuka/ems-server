package com.blackstuka.ems.service.impl;

import com.blackstuka.ems.dto.DashboardStatsDTO;
import com.blackstuka.ems.entity.AttendanceSummary;
import com.blackstuka.ems.repository.AttendanceSummaryRepository;
import com.blackstuka.ems.repository.DeptRepository;
import com.blackstuka.ems.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DashboardServiceImpl {

    @Autowired private UserRepository userRepository;
    @Autowired private DeptRepository deptRepository;
    @Autowired private AttendanceSummaryRepository summaryRepository;

    public DashboardStatsDTO getDashboardStats() {
        DashboardStatsDTO dto = new DashboardStatsDTO();
        LocalDate today = LocalDate.now();

        // 1. 顶部三个基础指标
        dto.setTotalEmployees(userRepository.count());
        dto.setTotalDepts(deptRepository.count());
        dto.setTodayAbnormals(summaryRepository.countAbnormalsByDate(today));

        // 2. 部门饼图数据 (直接调用刚才写的神仙 SQL)
        dto.setDeptData(deptRepository.countEmployeesGroupByDept());

        // 3. ★ 核心算法：近 7 天考勤趋势数据组装
        List<Object> dates = new ArrayList<>();
        List<Object> normals = new ArrayList<>();
        List<Object> abnormals = new ArrayList<>();
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        // 循环推算过去 7 天 (从 i = 6 递减到 0)
        for (int i = 6; i >= 0; i--) {
            LocalDate targetDate = today.minusDays(i);
            dates.add(targetDate.format(formatter)); // 填入 X 轴日期，如 "03-20"

            // 查出这天所有的考勤记录
            List<AttendanceSummary> dailyRecords = summaryRepository.findByAttendanceDate(targetDate);
            
            long normalCount = 0;
            long abnormalCount = 0;
            
            for (AttendanceSummary record : dailyRecords) {
                if (record.getStatus() == 0) {
                    normalCount++;
                } else {
                    abnormalCount++; // status > 0 的全是异常
                }
            }
            
            normals.add(normalCount);     // 填入绿色的正常柱子
            abnormals.add(abnormalCount); // 填入红色的异常柱子
        }

        // 把拼装好的 3 个 List 塞进一个 Map 里
        Map<String, List<Object>> attendanceData = new HashMap<>();
        attendanceData.put("dates", dates);
        attendanceData.put("normals", normals);
        attendanceData.put("abnormals", abnormals);
        
        dto.setAttendanceData(attendanceData);

        return dto;
    }
}