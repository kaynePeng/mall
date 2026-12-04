package com.mall;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

/**
 * 管理后台服务：独立进程（8081），只暴露 /api/admin/** 与管理端登录。
 * 建表与种子由 mall-server 负责，这里不做 sql 初始化（见 application.yml 的 spring.sql.init.mode=never）。
 */
@SpringBootApplication(scanBasePackages = "com.mall")
@MapperScan("com.mall.mapper")
public class AdminApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
        SpringApplication.run(AdminApplication.class, args);
    }
}



