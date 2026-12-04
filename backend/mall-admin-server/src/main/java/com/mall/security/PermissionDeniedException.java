package com.mall.security;

/**
 * 权限拒绝：由 AdminPermInterceptor 抛出，AdminPermDeniedHandler 统一转 HTTP 403。
 */
public class PermissionDeniedException extends RuntimeException {

    public PermissionDeniedException(String message) {
        super(message);
    }
}
