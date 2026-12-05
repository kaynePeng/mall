package com.mall.security;

/**
 * 当前请求的管理员 id（审计字段 created_by 用）。
 * 管理员资料与权限码不放这里：那是账号维度的数据，跨请求复用，统一在 AdminPrincipalService（Redis）。
 */
public final class AdminContext {

    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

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

    public static void clear() {
        CURRENT.remove();
    }
}