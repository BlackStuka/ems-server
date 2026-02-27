package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.AttendanceSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceSummaryRepository extends JpaRepository<AttendanceSummary, Long> {

    // 查找某员工今天的汇总记录
    AttendanceSummary findByUserIdAndAttendanceDate(Integer userId, LocalDate attendanceDate);

    // 查询某用户某个月的考勤 (对应前端 MyAttendance 页面的需求)
    // 假设 month 格式为 "2026-02"
    @Query("SELECT s FROM AttendanceSummary s WHERE s.userId = :userId AND DATE_FORMAT(s.attendanceDate, '%Y-%m') = :month ORDER BY s.attendanceDate DESC")
    List<AttendanceSummary> findByUserIdAndMonth(Integer userId, String month);


}