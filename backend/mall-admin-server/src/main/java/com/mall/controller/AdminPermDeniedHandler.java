package com.mall.controller;

import com.mall.common.Result;
import com.mall.security.PermissionDeniedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @RequirePerm 拒绝时回 HTTP 403 + 统一结构，前端弹提示而不是落到默认错误页。
 * 缺哪个权限码只记日志，不回给调用方（避免把权限清单泄露给越权者）。
 */
@RestControllerAdvice
public class AdminPermDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(AdminPermDeniedHandler.class);

    @ExceptionHandler(PermissionDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handle(PermissionDeniedException e) {
        log.warn("接口权限拒绝：{}", e.getMessage());
        return Result.fail(403, "无权访问该功能：当前账号的角色未授予对应权限");
    }
}
