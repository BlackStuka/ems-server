package com.blackstuka.ems.controller;

import com.blackstuka.ems.common.Result;
import com.blackstuka.ems.entity.Leave;
import com.blackstuka.ems.entity.User;
import com.blackstuka.ems.repository.UserRepository;
import com.blackstuka.ems.service.LeaveService;
import com.blackstuka.ems.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/leave")
public class LeaveController {

    @Autowired
    private LeaveService leaveService;
    
    @Autowired
    private UserRepository userRepository;

    // 1. 员工发起请假
    @PostMapping("/apply")
    public Result<Void> apply(@RequestBody Leave leave, HttpServletRequest request) {
        Integer userId = getUserIdFromToken(request);
        leaveService.applyLeave(leave, userId);
        return Result.success();
    }

    // 2. 员工查询自己的请假记录
    @GetMapping("/my")
    public Result<List<Leave>> myLeaves(HttpServletRequest request) {
        Integer userId = getUserIdFromToken(request);
        return Result.success(leaveService.getMyLeaves(userId));
    }

    // 3. 经理查询本部门的请假记录
    @GetMapping("/dept")
    public Result<List<Leave>> deptLeaves(HttpServletRequest request) {
        Integer userId = getUserIdFromToken(request);
        User manager = userRepository.findById(userId).orElseThrow();
        // 只能看自己部门的
        return Result.success(leaveService.getDeptLeaves(manager.getDeptId()));
    }

    // 4. 经理审批请假
    @PostMapping("/audit")
    public Result<Void> audit(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Integer leaveId = (Integer) params.get("leaveId");
        Integer status = (Integer) params.get("status");
        String remark = (String) params.get("remark");
        Integer auditorId = getUserIdFromToken(request);

        leaveService.auditLeave(leaveId, status, remark, auditorId);
        return Result.success();
    }

    // 提取公共方法：解析Token获取当前登录用户ID
    private Integer getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("token");
        return (Integer) JwtUtil.verifyToken(token).get("userId");
    }
}