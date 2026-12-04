package com.mall.config;

import com.mall.service.auth.AdminAuthService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动后补建默认管理员。放在 runner 里而不是 @PostConstruct，确保 schema.sql 已经执行过。
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private final AdminAuthService adminAuthService;

    public AdminBootstrap(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @Override
    public void run(ApplicationArguments args) {
        adminAuthService.bootstrap();
    }
}



