package com.mall.security;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 自研权限体系的兜底：启动时扫描所有 /api/admin/** 接口，没有 @RequirePerm 又不在白名单的直接拦启动。
 *
 * 这是自研注解唯一的安全支点——少了它，谁忘标注解就是一条静默放行的后门。
 * 新增不需要权限的管理端接口时，往 WHITELIST 里加一行并写清理由。
 */
@Component
public class AdminPermCoverageCheck implements ApplicationRunner {

    /** 确实不该带权限码的接口：登录入口、菜单下发、当前账号信息 */
    private static final Set<String> WHITELIST = Set.of(
            "POST /api/admin/auth/login",
            "GET /api/admin/auth/profile",
            "GET /api/admin/menus");

    private static final String PREFIX = "/api/admin/";

    private final RequestMappingHandlerMapping handlerMapping;

    public AdminPermCoverageCheck(RequestMappingHandlerMapping handlerMapping) {
        this.handlerMapping = handlerMapping;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = new ArrayList<>();
        for (var entry : handlerMapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo info = entry.getKey();
            HandlerMethod handlerMethod = entry.getValue();
            if (hasRequirePerm(handlerMethod)) {
                continue;
            }
            for (String pattern : info.getPatternValues()) {
                if (!pattern.startsWith(PREFIX)) {
                    continue;
                }
                Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
                if (methods.isEmpty()) {
                    missing.add("ANY " + pattern);
                    continue;
                }
                for (RequestMethod method : methods) {
                    String key = method.name() + " " + pattern;
                    if (!WHITELIST.contains(key)) {
                        missing.add(key);
                    }
                }
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("管理端接口缺少 @RequirePerm 且不在白名单：\n  "
                    + String.join("\n  ", missing));
        }
    }

    private boolean hasRequirePerm(HandlerMethod handlerMethod) {
        return AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getMethod(), RequirePerm.class) != null
                || AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequirePerm.class) != null;
    }
}
