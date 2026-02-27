package com.blackstuka.ems.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {

//    虽然 RestTemplate 类在 jar 包里，但 Spring Boot 默认不会把它注册为 Bean。
//    你需要手动添加一个配置类，否则 UserServiceImpl 里 @Autowired private RestTemplate restTemplate; 会报错找不到 Bean。
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000); // 连接超时 5秒
        factory.setReadTimeout(5000);    // 读取超时 5秒
        return new RestTemplate(factory);
    }
}