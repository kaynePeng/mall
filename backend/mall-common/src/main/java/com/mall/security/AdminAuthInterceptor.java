package com.mall.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.ErrorCode;
import com.mall.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 管理端鉴权：/api/admin/** 只认带 scope=admin 的 token，C 端 token 一律 401。
 */
@Component
public class AdminAuthInterceptor implements AsyncHandlerInterceptor {

    private static final String BEARER = "Bearer ";

    private final AdminJwtUtil adminJwtUtil;
    private final ObjectMapper objectMapper;

    public AdminAuthInterceptor(AdminJwtUtil adminJwtUtil, ObjectMapper objectMapper) {
        this.adminJwtUtil = adminJwtUtil;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !(handler instanceof HandlerMethod)) {
            return true;
        }
        String uri = request.getRequestURI();
        // 只有登录接口免鉴权，profile 等必须带 token（否则上下文拿不到人）
        if ("/api/admin/auth/login".equals(uri)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            return reject(response, "请先登录管理后台");
        }
        try {
            var claims = adminJwtUtil.parse(header.substring(BEARER.length()).trim());
            if (!AdminJwtUtil.SCOPE_ADMIN.equals(claims.get("scope", String.class))) {
                return reject(response, "该凭证无管理权限");
            }
            AdminContext.set(Long.valueOf(claims.getSubject()));
            return true;
        } catch (Exception e) {
            return reject(response, "管理凭证无效或已过期");
        }
    }

    private boolean reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(
                Result.fail(ErrorCode.UNAUTHORIZED.getCode(), message)));
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        AdminContext.clear();
    }

    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response,
                                               Object handler) {
        AdminContext.clear();
    }
}




