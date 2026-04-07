package com.blackstuka.ems.config;

import com.blackstuka.ems.utils.FileUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // 1. 全局跨域配置 (解决 CORS 报错的核心)
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // 匹配所有接口
                .allowedOriginPatterns("*") // 允许所有前端地址(如 localhost)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允许的请求方式
                .allowedHeaders("*") // 允许的请求头 (包括 token)
                .allowCredentials(true) // 允许携带 Cookie/凭证
                .maxAge(3600); // 预检请求缓存时间
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**")  // 拦截所有路径
                // 放行登录,注册和图片访问
                .excludePathPatterns(
                        "/user/login",
                        "/user/add",
                        "/image/**",
                        "/attendance/check-in"
                );
    }

    // 资源映射配置
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // ★ 这里只需要拿到 BASE_UPLOAD_DIR (根目录) 即可
        String uploadPath = FileUtil.BASE_UPLOAD_DIR;

        // 这样 /images/avatars/1.jpg 就会映射到 uploads/avatars/1.jpg
        registry.addResourceHandler("/image/**")
                .addResourceLocations("file:" + uploadPath);
    }
}