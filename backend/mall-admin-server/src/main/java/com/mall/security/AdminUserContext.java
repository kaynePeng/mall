package com.mall.security;

import com.mall.service.system.AdminUserInfo;

/**
 * 当前请求的管理端用户信息（ThreadLocal），一个请求只解析一次。
 * 由 AdminPermInterceptor 在 preHandle 装配，查找顺序：本上下文 → Redis → 数据库。
 *
 * 业务代码直接 {@link #get()} / {@link #require()} 取，不需要注入缓存服务。
 * 作用域是请求线程，跨线程（@Async、手起线程）取不到，那种场景要把 AdminUserInfo 当参数显式传下去。
 */
public final class AdminUserContext {

    private static final ThreadLocal<AdminUserInfo> HOLDER = new ThreadLocal<>();

    private AdminUserContext() {
    }

    public static void set(AdminUserInfo userInfo) {
        HOLDER.set(userInfo);
    }

    public static AdminUserInfo get() {
        return HOLDER.get();
    }

    /** 取当前管理员信息；没装配就报错，避免业务层拿到 null 后写出不带操作人的数据 */
    public static AdminUserInfo require() {
        AdminUserInfo userInfo = HOLDER.get();
        if (userInfo == null) {
            throw new IllegalStateException("管理端用户信息缺失");
        }
        return userInfo;
    }

    public static void clear() {
        HOLDER.remove();
    }
}