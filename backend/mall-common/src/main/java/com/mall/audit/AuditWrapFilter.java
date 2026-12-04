package com.mall.audit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;

/**
 * 请求/响应体捕获，两端共用。跳过自己记自己（审计/登录日志查询）、登录接口和支付回调，
 * 它们要么响应太大要么涉及敏感凭证。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class AuditWrapFilter extends OncePerRequestFilter {

    public static final String ATTR_REQ = "mall.audit.req";
    public static final String ATTR_RESP = "mall.audit.resp";
    public static final int MAX_BODY = 4000;

    private static final String[] SKIP_PREFIXES = {
            "/api/admin/audits", "/api/admin/login-logs", "/api/admin/auth/",
            "/api/auth/", "/api/pay/notify"
    };

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/") || shouldSkip(uri)) {
            chain.doFilter(request, response);
            return;
        }
        ContentCachingRequestWrapper wrappedReq = new ContentCachingRequestWrapper(request, MAX_BODY);
        ContentCachingResponseWrapper wrappedResp = new ContentCachingResponseWrapper(response);
        request.setAttribute(ATTR_REQ, wrappedReq);
        request.setAttribute(ATTR_RESP, wrappedResp);
        try {
            chain.doFilter(wrappedReq, wrappedResp);
        } finally {
            try {
                wrappedResp.copyBodyToResponse();
            } catch (IOException ignored) {
                // 响应已提交等情况，忽略
            }
        }
    }

    private boolean shouldSkip(String uri) {
        for (String prefix : SKIP_PREFIXES) {
            if (uri.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
