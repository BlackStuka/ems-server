package com.blackstuka.ems.config;

import com.blackstuka.ems.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 OPTIONS 请求 (CORS 预检)
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        // 从 Header 中获取 token
        String token = request.getHeader("token");
        if (token == null || token.isEmpty()) {
            response.setStatus(401); // 无权限
            return false;
        }

        try {
            // 验证令牌，如果失败会抛出异常
            JwtUtil.verifyToken(token);
            return true; // 放行
        } catch (Exception e) {
            response.setStatus(401);
            return false;
        }
    }
}