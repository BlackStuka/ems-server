package com.blackstuka.ems;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // 开启定时任务
public class EmsServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmsServerApplication.class, args);
    }

}
