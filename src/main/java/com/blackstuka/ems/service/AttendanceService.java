package com.blackstuka.ems.service;

import com.blackstuka.ems.entity.AttendanceSummary;
import java.util.List;

public interface AttendanceService {
    // 人脸打卡核心逻辑
    boolean checkInByFace(String captureImageBase64);

    // 获取员工某月的考勤汇总
    List<AttendanceSummary> findByUserIdAndMonth(Integer userId, String month);
}