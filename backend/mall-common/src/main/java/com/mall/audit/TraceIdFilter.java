package com.mall.audit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * TraceId 过滤器：每个请求生成一个 TraceId 写进 MDC，供操作审计落库（sys_operate_audits.trace_id）
 * 与日志链路排查使用；请求结束清理 MDC。两端共用。
 * 顺序比 AuditWrapFilter 更早，保证审计拦截器读得到。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TraceIdFilter extends OncePerRequestFilter {

    public static final String TRACE_ID = "TRACE_ID";
    public static final String REMOTE_IP = "REMOTE_IP";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = UUID.randomUUID().toString().replace("-", "");
        MDC.put(TRACE_ID, traceId);
        MDC.put(REMOTE_IP, clientIp(request));
        response.setHeader("X-Trace-Id", traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(TRACE_ID);
            MDC.remove(REMOTE_IP);
        }
    }

    /** 前端可能经代理访问，优先取转发头；IPv6 回环统一成 127.0.0.1，便于展示 */
    public static String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) {
            return normalize(ip.split(",")[0].trim());
        }
        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isBlank()) {
            return normalize(ip.trim());
        }
        return normalize(request.getRemoteAddr());
    }

    private static String normalize(String ip) {
        if (ip == null) {
            return null;
        }
        if ("::1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
            return "127.0.0.1";
        }
        return ip;
    }
}
