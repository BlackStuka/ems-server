package com.blackstuka.ems.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data // 如果你没用 Lombok，请手动生成 Getter 和 Setter
public class DashboardStatsDTO {
    private long totalEmployees;   // 在职总人数
    private long totalDepts;       // 部门总数
    private long todayAbnormals;   // 今日异常打卡人次
    
    // 各部门人数占比 (ECharts 饼图格式: [{name: "研发部", value: 45}, ...])
    private List<Map<String, Object>> deptData;
    
    // 近7天考勤趋势 (ECharts 柱状图格式: {dates: [], normals: [], abnormals: []})
    private Map<String, List<Object>> attendanceData; 
}