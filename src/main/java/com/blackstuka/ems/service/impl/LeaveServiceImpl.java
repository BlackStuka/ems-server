package com.blackstuka.ems.service.impl;

import com.blackstuka.ems.entity.Leave;
import com.blackstuka.ems.entity.User;
import com.blackstuka.ems.repository.LeaveRepository;
import com.blackstuka.ems.repository.UserRepository;
import com.blackstuka.ems.service.LeaveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LeaveServiceImpl implements LeaveService {

    @Autowired
    private LeaveRepository leaveRepository;
    @Autowired
    private UserRepository userRepository;

    @Override
    public void applyLeave(Leave leave, Integer userId) {
        // 自动补全申请人的基本信息
        User user = userRepository.findById(userId).orElseThrow();
        leave.setUserId(userId);
        leave.setDeptId(user.getDeptId());
        leave.setAuditStatus(0); // 待审核
        
        leaveRepository.save(leave);
    }

    @Override
    public List<Leave> getMyLeaves(Integer userId) {
        return leaveRepository.findByUserIdOrderByCreateTimeDesc(userId);
    }

    @Override
    public List<Leave> getDeptLeaves(Integer deptId) {
        return leaveRepository.findByDeptIdOrderByCreateTimeDesc(deptId);
    }

    @Override
    public void auditLeave(Integer leaveId, Integer status, String remark, Integer auditorId) {
        Leave leave = leaveRepository.findById(leaveId)
                .orElseThrow(() -> new RuntimeException("假条不存在"));
        
        // 如果已经审批过，防止重复审批
        if (leave.getAuditStatus() != 0) {
            throw new RuntimeException("该单据已处理，请勿重复审批");
        }

        leave.setAuditStatus(status);
        leave.setAuditRemark(remark);
        leave.setAuditorId(auditorId);
        
        leaveRepository.save(leave);
    }
}