package com.mall.common;

/**
 * 未登录 / 凭证失效：由全局异常处理转成 HTTP 401，前端 request.ts 据此清 token 并跳登录。
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException() {
        this(ErrorCode.UNAUTHORIZED.getDefaultMessage());
    }

    public UnauthorizedException(String message) {
        super(message);
    }
}


