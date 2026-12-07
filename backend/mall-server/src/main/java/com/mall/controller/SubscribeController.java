package com.mall.controller;

import com.mall.common.Result;
import com.mall.notify.SubscribeMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序订阅消息：只下发模板 ID，真正的发送在支付回调、发货、退款时由后端触发。
 * 未配置时返回空列表，前端据此跳过授权弹窗。
 */
@Tag(name = "订阅消息")
@RestController
@RequestMapping("/api/subscribe")
@RequiredArgsConstructor
public class SubscribeController {

    private final SubscribeMessageService subscribeMessageService;

    @Operation(summary = "获取可订阅的模板 ID 列表")
    @GetMapping("/templates")
    public Result<List<String>> templates() {
        return Result.ok(subscribeMessageService.templateIds());
    }
}