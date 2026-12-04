package com.mall;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@MapperScan("com.mall.mapper")
@EnableScheduling
public class MallApplication {

    public static void main(String[] args) {
        // 业务时间统一按东八区：容器/jar 进程默认可能是 UTC，会让 create_time 少 8 小时、超时关单提前触发
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
        SpringApplication.run(MallApplication.class, args);
    }
}
