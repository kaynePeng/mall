package com.mall.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.entity.system.SysOperateAudit;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 操作审计拦截器：请求处理完在 afterCompletion 记一条（端、模块、方法、URI、耗时、结果、请求/响应、异常）。
 * 两端共用：操作人由各端 AuditOperatorResolver 提供，匿名请求不记。
 * shortcut: 只入队不等待落库；队列满由请求线程兜底同步写，具体见 {@link AuditFlusher}。
 * 注册在鉴权拦截器之后（order 更大），afterCompletion 先于它执行，此时用户上下文还在。
 */
@Component
public class AuditInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuditInterceptor.class);
    private static final String ATTR_START = "mall.audit.start";
    private static final long SLOW_MS = 2000;

    private final AuditOperatorResolver operatorResolver;
    private final AuditMeta auditMeta;
    private final AuditFlusher auditFlusher;
    private final ObjectMapper objectMapper;
    /** 是否连 GET 查询也记：管理后台记，C 端只记写操作 */
    private final boolean recordGet;

    public AuditInterceptor(AuditOperatorResolver operatorResolver, AuditMeta auditMeta, AuditFlusher auditFlusher,
                            ObjectMapper objectMapper,
                            @Value("${app.audit.record-get:false}") boolean recordGet) {
        this.operatorResolver = operatorResolver;
        this.auditMeta = auditMeta;
        this.auditFlusher = auditFlusher;
        this.objectMapper = objectMapper;
        this.recordGet = recordGet;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (handler instanceof HandlerMethod) {
            request.setAttribute(ATTR_START, System.currentTimeMillis());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        if (!(handler instanceof HandlerMethod)) {
            return;
        }
        Long start = (Long) request.getAttribute(ATTR_START);
        if (start == null) {
            return;
        }
        if (!recordGet && "GET".equalsIgnoreCase(request.getMethod())) {
            return;
        }
        AuditOperator operator;
        try {
            operator = operatorResolver.resolve();
        } catch (Exception e) {
            operator = null;
        }
        if (operator == null) {
            return;
        }
        try {
            SysOperateAudit audit = build(request, start, operator, ex, (HandlerMethod) handler);
            // 入队即返回；队列满（或已停机）才在请求线程同步写，保证不丢
            if (!auditFlusher.offer(audit)) {
                auditFlusher.writeOne(audit);
            }
        } catch (Exception e) {
            // 审计失败不阻断业务请求
            log.warn("操作审计落库失败 uri={}", request.getRequestURI(), e);
        }
    }

    private SysOperateAudit build(HttpServletRequest request, long start, AuditOperator operator, Exception ex,
                                  HandlerMethod handler) {
        String uri = request.getRequestURI();
        SysOperateAudit a = new SysOperateAudit();
        a.setPlatform(operator.platform());
        a.setModule(auditMeta.module(handler, uri));
        a.setAction(auditMeta.action(request.getMethod()));
        a.setTraceId(MDC.get(TraceIdFilter.TRACE_ID));
        a.setEventId(UUID.randomUUID().toString().replace("-", ""));
        a.setMethod(request.getMethod());
        a.setUri(uri + (request.getQueryString() == null ? "" : "?" + request.getQueryString()));
        a.setPage(request.getHeader("X-Current-Page"));
        a.setIp(clientIp(request));
        a.setCreateTime(LocalDateTime.now());
        a.setBusinessId(extractBusinessId(uri));
        a.setOperatorNo(operator.no());
        a.setOperatorName(operator.name());

        long cost = System.currentTimeMillis() - start;
        a.setCostMs(cost);
        a.setSlow(cost >= SLOW_MS ? 1 : 0);
        a.setRequestParams(captureRequest(request));
        String body = captureResponse(request);
        a.setResponse(body);

        if (ex != null) {
            a.setResult("失败");
            a.setMessage(truncate(ex.getMessage(), 2000));
            a.setExceptionType(ex.getClass().getName());
            a.setExceptionMsg(truncate(ex.getMessage(), 1000));
            a.setExceptionStack(truncate(stackOf(ex), AuditWrapFilter.MAX_BODY));
        } else {
            parseResult(body, a);
        }
        return a;
    }

    private void parseResult(String body, SysOperateAudit a) {
        if (body == null || body.isBlank()) {
            a.setResult("成功");
            return;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            a.setResult(root.path("code").asInt(0) == 0 ? "成功" : "失败");
            a.setMessage(truncate(root.path("message").asText(""), 2000));
        } catch (Exception e) {
            a.setResult("成功");
        }
    }

    private String captureRequest(HttpServletRequest request) {
        try {
            if ("GET".equalsIgnoreCase(request.getMethod())) {
                String q = request.getQueryString();
                if (q == null || q.isBlank()) {
                    return "{}";
                }
                Map<String, String> params = new LinkedHashMap<>();
                for (String pair : q.split("&")) {
                    if (pair.isEmpty()) {
                        continue;
                    }
                    String[] kv = pair.split("=", 2);
                    String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
                    String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
                    params.put(key, value);
                }
                return truncate(objectMapper.writeValueAsString(params), AuditWrapFilter.MAX_BODY);
            }
            Object o = request.getAttribute(AuditWrapFilter.ATTR_REQ);
            if (o instanceof ContentCachingRequestWrapper cw) {
                byte[] buf = cw.getContentAsByteArray();
                return buf.length == 0 ? "{}" : truncate(new String(buf, StandardCharsets.UTF_8), AuditWrapFilter.MAX_BODY);
            }
        } catch (Exception ignored) {
            // 拿不到就记空
        }
        return "{}";
    }

    private String captureResponse(HttpServletRequest request) {
        try {
            Object o = request.getAttribute(AuditWrapFilter.ATTR_RESP);
            if (o instanceof ContentCachingResponseWrapper cw) {
                byte[] buf = cw.getContentAsByteArray();
                return buf.length == 0 ? "" : truncate(new String(buf, StandardCharsets.UTF_8), AuditWrapFilter.MAX_BODY);
            }
        } catch (Exception ignored) {
            // 拿不到就记空
        }
        return "";
    }

    private Long extractBusinessId(String uri) {
        String[] segs = uri.split("/");
        for (int i = segs.length - 1; i >= 0; i--) {
            if (segs[i].matches("\\d+")) {
                try {
                    return Long.valueOf(segs[i]);
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    /** 前端可能经代理访问，优先取转发头里的真实 IP */
    private String clientIp(HttpServletRequest request) {
        return TraceIdFilter.clientIp(request);
    }

    private String stackOf(Exception ex) {
        StringWriter sw = new StringWriter();
        ex.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() > max ? s.substring(0, max) : s;
    }
}
