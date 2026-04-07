package com.blackstuka.ems.config;

import com.blackstuka.ems.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 OPTIONS 预检请求 (针对跨域)
        if ("OPTIONS".equals(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return true;
        }

        // 1. 获取请求头里的 token
        String token = request.getHeader("token");

        // 2. 验证 token
        try {
            if (token == null || token.isEmpty()) {
                throw new RuntimeException("Token为空");
            }
            // 解析并验证 Token (如果过期或被篡改，这里会抛出异常)
            Map<String, Object> claims = JwtUtil.verifyToken(token);
            // 可以选择把用户信息放进 request 属性里供 Controller 直接取用
            request.setAttribute("claims", claims);
            return true; // 验证通过，放行！

        } catch (Exception e) {
            // ★ 核心逻辑：验证失败，必须设置 HTTP 状态码为 401
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            // 解决跨域时 401 响应不带 CORS 头导致前端拿不到状态码的问题
            response.setHeader("Access-Control-Allow-Origin", request.getHeader("Origin"));
            response.setHeader("Access-Control-Allow-Credentials", "true");
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\": 401, \"msg\": \"未登录或Token已过期\"}");
            return false; // 拦截请求！
        }
    }
}