package com.mall.security;

import com.mall.common.UnauthorizedException;

/**
 * 登录用户上下文（ThreadLocal），只在一次请求内有效。
 */
public final class UserContext {

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId) {
        HOLDER.set(userId);
    }

    public static Long get() {
        return HOLDER.get();
    }

    /** 取当前用户 id；未登录直接拒绝，避免业务层拿到 null 后误操作用户数据 */
    public static Long requireUserId() {
        Long id = HOLDER.get();
        if (id == null) {
            throw new UnauthorizedException();
        }
        return id;
    }

    public static void clear() {
        HOLDER.remove();
    }
}


