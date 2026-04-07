package com.blackstuka.ems.controller;

import com.blackstuka.ems.common.Result;
import com.blackstuka.ems.entity.AttendanceSummary;
import com.blackstuka.ems.service.AttendanceService;
import com.blackstuka.ems.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    // 手动打卡
    @PostMapping("/manual-punch")
    public Result<String> manualPunch(HttpServletRequest request) {
        try {
            // 从拦截器中获取解析好的 Token 信息
            String token = request.getHeader("token");
            Map<String, Object> claims = JwtUtil.verifyToken(token);
            Integer userId = (Integer) claims.get("userId");

            // 调用 Service 层处理打卡逻辑
            attendanceService.manualPunch(userId);
            return Result.success("手动打卡成功！");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(e.getMessage());
        }
    }

    // 人脸打卡接口
    @PostMapping("/check-in")
    public Result<String> checkIn(@RequestBody Map<String, String> params) {
        String imageBase64 = params.get("image");
        if (imageBase64 == null) {
            return Result.error("图片不能为空");
        }

        try {
            boolean success = attendanceService.checkInByFace(imageBase64);
            if (success) {
                return Result.success("打卡成功"); // code 200
            } else {
                // 这里修改：返回 code 500 或者自定义 code，但 msg 不要写得太惊悚
                // 前端收到这个后，什么都不提示，默默进行下一次抓拍
                return Result.error("未匹配");
            }
        } catch (Exception e) {
            // 也不要报错，静默失败
            return Result.error("识别中...");
        }
    }

    @GetMapping("/my")
    public Result<List<AttendanceSummary>> getMyAttendance(@RequestParam String month, HttpServletRequest request) {
        // 1. 从请求头拿到 Token，解析出当前是谁在查
        String token = request.getHeader("token");
        Map<String, Object> claims = JwtUtil.verifyToken(token);
        Integer userId = (Integer) claims.get("userId");

        // 2. 调用 Service 查询该月的汇总记录
        List<AttendanceSummary> list = attendanceService.findByUserIdAndMonth(userId, month);

        return Result.success(list);
    }
}