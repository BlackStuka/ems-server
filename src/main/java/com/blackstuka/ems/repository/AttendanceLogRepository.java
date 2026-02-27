package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.AttendanceLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

public interface AttendanceLogRepository extends JpaRepository<AttendanceLog, Long> {
    
    // 查找某用户最后一次打卡的记录（用于防抖判定）
    AttendanceLog findTopByUserIdOrderByPunchTimeDesc(Integer userId);
}