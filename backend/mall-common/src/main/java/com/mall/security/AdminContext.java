package com.mall.security;

import java.util.Set;

/**
 * 当前请求的管理员 id（审计字段 created_by 用）与权限码缓存。
 * 权限码由 AdminPermInterceptor 在第一次判定时解析（一次查库），同一请求内后续判定直接读缓存，请求结束统一 clear。
 */
public final class AdminContext {

    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();
    private static final ThreadLocal<Set<String>> PERMS = new ThreadLocal<>();

    private AdminContext() {
    }

    public static void set(Long adminId) {
        CURRENT.set(adminId);
    }

    public static Long get() {
        return CURRENT.get();
    }

    public static Long require() {
        Long id = CURRENT.get();
        if (id == null) {
            throw new IllegalStateException("管理员上下文缺失");
        }
        return id;
    }

    /** 缓存本请求解析出的权限码；null 表示尚未解析 */
    public static void cachePermissions(Set<String> perms) {
        PERMS.set(perms);
    }

    public static Set<String> cachedPermissions() {
        return PERMS.get();
    }

    public static void clear() {
        CURRENT.remove();
        PERMS.remove();
    }
}

