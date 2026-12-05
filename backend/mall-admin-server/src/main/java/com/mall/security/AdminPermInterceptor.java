package com.mall.security;

import lombok.RequiredArgsConstructor;
import com.mall.service.system.AdminUserInfoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 接口级权限：读 @RequirePerm（方法级优先、类级兜底）判定当前登录账号。
 *
 * 两个职责：
 * 1. 每个 /api/admin/** 请求在这里装配一次 AdminUserContext（上下文 → Redis → 数据库），
 *    业务代码直接 AdminUserContext.require() 取，不用再注入缓存服务；
 * 2. 按 @RequirePerm 判权限，权限码来自已装配的用户信息，不再单独查库。
 * 账号被停用/删除时装配会抛 UNAUTHORIZED，顺带把失效凭证挡掉。
 * 必须排在 AdminAuthInterceptor 之后——401 与当前管理员由它先给。
 */
@Component
@RequiredArgsConstructor
public class AdminPermInterceptor implements HandlerInterceptor {

    private static final String WILDCARD = "*";

    private final AdminUserInfoService adminUserInfoService;


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        // 线程池复用，先清掉上一个请求可能残留的值
        AdminUserContext.clear();
        Long adminId = AdminContext.get();
        if (adminId != null) {
            // 每个请求只在这里装配一次：命中上下文/Redis，账号停用会直接抛 UNAUTHORIZED
            adminUserInfoService.get(adminId);
        }
        RequirePerm required = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getMethod(), RequirePerm.class);
        if (required == null) {
            required = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequirePerm.class);
        }
        if (required == null) {
            // 没有注解 = 不需要权限；管理端接口的漏配由 AdminPermCoverageCheck 启动时兜住
            return true;
        }
        if (!hasAny(required.value())) {
            throw new PermissionDeniedException("缺少权限：" + String.join("/", required.value()));
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        AdminUserContext.clear();
    }

    private boolean hasAny(String[] perms) {
        if (AdminContext.get() == null) {
            return false;
        }
        Set<String> owned = AdminUserContext.require().getPermissions();
        if (owned.contains(WILDCARD)) {
            return true;
        }
        for (String perm : perms) {
            if (owned.contains(perm)) {
                return true;
            }
        }
        return false;
    }
}
