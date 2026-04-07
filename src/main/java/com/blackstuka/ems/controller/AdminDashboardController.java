package com.blackstuka.ems.controller;

import com.blackstuka.ems.common.Result;
import com.blackstuka.ems.dto.DashboardStatsDTO;
import com.blackstuka.ems.service.impl.DashboardServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/dashboard")
public class AdminDashboardController {

    @Autowired
    private DashboardServiceImpl dashboardService;

    @GetMapping("/stats")
    public Result<DashboardStatsDTO> getStats() {
        try {
            DashboardStatsDTO stats = dashboardService.getDashboardStats();
            return Result.success(stats);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取大屏数据失败");
        }
    }
}