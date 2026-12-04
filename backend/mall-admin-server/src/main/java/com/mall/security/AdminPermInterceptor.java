package com.mall.security;

import com.mall.service.system.AdminPermissionService;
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
 * 权限码每请求只解析一次，缓存在 AdminContext，同一请求内多次判定复用；
 * 超级管理员（库里的 *）直接放行，不需要展开成全量权限码。
 * 必须排在 AdminAuthInterceptor 之后——401 与当前管理员由它先给。
 */
@Component
public class AdminPermInterceptor implements HandlerInterceptor {

    private static final String WILDCARD = "*";

    private final AdminPermissionService adminPermissionService;

    public AdminPermInterceptor(AdminPermissionService adminPermissionService) {
        this.adminPermissionService = adminPermissionService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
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

    private boolean hasAny(String[] perms) {
        Long adminId = AdminContext.get();
        if (adminId == null) {
            return false;
        }
        Set<String> owned = AdminContext.cachedPermissions();
        if (owned == null) {
            owned = adminPermissionService.permissions(adminId);
            AdminContext.cachePermissions(owned);
        }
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
