package com.blackstuka.ems.service;
import com.blackstuka.ems.entity.Leave;
import java.util.List;

public interface LeaveService {
    void applyLeave(Leave leave, Integer userId); // 发起请假
    List<Leave> getMyLeaves(Integer userId);      // 我的请假
    List<Leave> getDeptLeaves(Integer deptId);    // 部门请假(供经理看)
    void auditLeave(Integer leaveId, Integer status, String remark, Integer auditorId); // 审批
}