package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.AttendanceSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceSummaryRepository extends JpaRepository<AttendanceSummary, Long> {

    // 查找某员工今天的汇总记录
    AttendanceSummary findByUserIdAndAttendanceDate(Integer userId, LocalDate attendanceDate);

    // 查询某用户某个月的考勤 (对应前端 MyAttendance 页面的需求)
    // 假设 month 格式为 "2026-02"
    @Query("SELECT s FROM AttendanceSummary s WHERE s.userId = :userId AND DATE_FORMAT(s.attendanceDate, '%Y-%m') = :month ORDER BY s.attendanceDate DESC")
    List<AttendanceSummary> findByUserIdAndMonth(Integer userId, String month);

    // 统计某天某种状态（或异常状态）的人数
    // status > 0 代表异常 (1迟到, 2早退, 3迟到早退, 4缺勤)
    @Query("SELECT COUNT(s) FROM AttendanceSummary s WHERE s.attendanceDate = :date AND s.status > 0")
    long countAbnormalsByDate(@Param("date") LocalDate date);

    // 查询某天所有的考勤记录 (用于统计近7天的正常和异常)
    List<AttendanceSummary> findByAttendanceDate(LocalDate date);
}