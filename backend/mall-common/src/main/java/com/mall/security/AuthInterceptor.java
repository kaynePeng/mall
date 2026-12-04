package com.mall.security;

import com.mall.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 认证拦截器：校验 Authorization: Bearer <access token>。
 * 鉴权失败直接回 HTTP 401 + JSON body，前端 request.ts 依赖 401 触发重新登录。
 */
@Component
public class AuthInterceptor implements AsyncHandlerInterceptor {

    private static final String BEARER = "Bearer ";

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtUtil jwtUtil, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        // 免鉴权接口：登录、支付回调（微信服务器调用，靠验签而非 token 保证真实性）
        String uri = request.getRequestURI();
        if (uri.startsWith("/api/auth/") || uri.startsWith("/api/pay/notify")) {
            return true;
        }
        // /api/admin/** 走管理端独立鉴权，这里必须放行，否则 C 端 token 校验会先把它挡掉
        if (uri.startsWith("/api/admin/")) {
            return true;
        }
        // 商品浏览类接口未登录也要能看，由 @PublicApi 显式标记
        HandlerMethod handlerMethod = (HandlerMethod) handler;
        if (handlerMethod.hasMethodAnnotation(PublicApi.class)
                || handlerMethod.getBeanType().isAnnotationPresent(PublicApi.class)) {
            return true;
        }

        String token = resolveToken(request);
        if (token == null) {
            return reject(response, "未登录或凭证缺失");
        }
        Long userId;
        io.jsonwebtoken.Claims claims;
        try {
            claims = jwtUtil.parse(token);
            userId = Long.valueOf(claims.getSubject());
        } catch (Exception e) {
            return reject(response, "登录凭证无效或已过期");
        }
        // 两端共用密钥，管理端 token 的 sub 是 admin id，不能当 C 端用户身份用
        if (AdminJwtUtil.SCOPE_ADMIN.equals(claims.get("scope", String.class))) {
            return reject(response, "该凭证无访问权限");
        }
        UserContext.set(userId);
        return true;
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER)) {
            return header.substring(BEARER.length()).trim();
        }
        return null;
    }

    private boolean reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(
                Result.fail(com.mall.common.ErrorCode.UNAUTHORIZED.getCode(), message)));
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        UserContext.clear();
    }

    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response,
                                               Object handler) {
        UserContext.clear();
    }
}


