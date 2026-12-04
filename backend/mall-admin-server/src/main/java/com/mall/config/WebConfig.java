package com.mall.config;

import com.mall.audit.AuditInterceptor;
import com.mall.security.AdminAuthInterceptor;
import com.mall.security.AdminPermInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 管理端拦截器与跨域：本服务只服务 /api/admin/**，全部要求 scope=admin 的 token。
 * 顺序：鉴权(0) → 权限判定(1) → 审计(2)。afterCompletion 逆序执行，所以审计落库时管理员上下文还在。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AdminAuthInterceptor adminAuthInterceptor;
    private final AdminPermInterceptor adminPermInterceptor;
    private final AuditInterceptor auditInterceptor;

    public WebConfig(AdminAuthInterceptor adminAuthInterceptor,
                     AdminPermInterceptor adminPermInterceptor,
                     AuditInterceptor auditInterceptor) {
        this.adminAuthInterceptor = adminAuthInterceptor;
        this.adminPermInterceptor = adminPermInterceptor;
        this.auditInterceptor = auditInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/api/admin/**")
                .order(0);
        registry.addInterceptor(adminPermInterceptor)
                .addPathPatterns("/api/admin/**")
                .order(1);
        registry.addInterceptor(auditInterceptor)
                .addPathPatterns("/api/admin/**")
                .order(2);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
