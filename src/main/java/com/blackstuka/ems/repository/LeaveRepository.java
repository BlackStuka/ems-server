package com.blackstuka.ems.repository;

import com.blackstuka.ems.entity.Leave;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LeaveRepository extends JpaRepository<Leave, Integer> {
    // 员工查询自己的请假记录
    List<Leave> findByUserIdOrderByCreateTimeDesc(Integer userId);
    
    // 经理查询本部门的请假记录
    List<Leave> findByDeptIdOrderByCreateTimeDesc(Integer deptId);
    /**
     * 查询某员工在指定时间点是否处于已通过的请假期间
     * 逻辑：auditStatus = 1 且 指定时间 在 startTime 和 endTime 之间
     */
    @Query("SELECT l FROM Leave l WHERE l.userId = :userId " +
            "AND l.auditStatus = 1 " +
            "AND :checkTime BETWEEN l.startTime AND l.endTime")
    List<Leave> findApprovedLeaveByTime(@Param("userId") Integer userId, @Param("checkTime") LocalDateTime checkTime);
}