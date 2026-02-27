package com.blackstuka.ems.controller;

import com.blackstuka.ems.common.Result;
import com.blackstuka.ems.entity.Salary;
import com.blackstuka.ems.service.impl.SalaryServiceImpl;
import com.blackstuka.ems.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/salary")
public class SalaryController {

    @Autowired
    private SalaryServiceImpl salaryService;

    // 1. 获取某月薪资单
    @GetMapping("/list")
    public Result<List<Salary>> list(@RequestParam String month) {
        return Result.success(salaryService.getSalaryByMonth(month));
    }

    // 2. 一键核算本月工资
    @PostMapping("/generate")
    public Result<Void> generate(@RequestParam String month) {
        salaryService.generateMonthlySalary(month);
        return Result.success();
    }

    // 3. 确认发放某人的工资
    @PostMapping("/issue/{id}")
    public Result<Void> issue(@PathVariable Integer id) {
        salaryService.issueSalary(id);
        return Result.success();
    }

    // 员工查看自己的工资条
    @GetMapping("/my")
    public Result<List<Salary>> mySalary(HttpServletRequest request) {
        String token = request.getHeader("token");
        Map<String, Object> claims = JwtUtil.verifyToken(token);
        Integer userId = (Integer) claims.get("userId");

        return Result.success(salaryService.getMySalaryHistory(userId));
    }
}