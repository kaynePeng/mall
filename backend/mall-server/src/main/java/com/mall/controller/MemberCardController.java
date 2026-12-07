package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.member.MemberCardVO;
import com.mall.dto.member.MemberOrderVO;
import com.mall.dto.member.MemberPlanVO;
import com.mall.dto.member.MemberPurchaseReq;
import com.mall.security.UserContext;
import com.mall.service.member.MemberCardOrderService;
import com.mall.service.member.MemberPlanService;
import com.mall.service.member.MemberSubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "付费会员")
@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
public class MemberCardController {

    private final MemberPlanService planService;
    private final MemberSubscriptionService subscriptionService;
    private final MemberCardOrderService memberCardOrderService;

    @Operation(summary = "可购买的会员套餐")
    @GetMapping("/plans")
    public Result<List<MemberPlanVO>> plans() {
        return Result.ok(planService.list(true));
    }

    @Operation(summary = "我的会员卡")
    @GetMapping("/card")
    public Result<MemberCardVO> card() {
        return Result.ok(subscriptionService.card(UserContext.requireUserId()));
    }

    @Operation(summary = "购买或续费会员卡（返回预支付参数）")
    @PostMapping("/orders")
    public Result<MemberOrderVO> purchase(@RequestBody @Valid MemberPurchaseReq req, HttpServletRequest request) {
        return Result.ok(memberCardOrderService.purchase(UserContext.requireUserId(), req.getPlanId(),
                req.getChannel(), clientIp(request)));
    }

    @Operation(summary = "会员订单支付状态（前端轮询）")
    @GetMapping("/orders/{orderNo}")
    public Result<MemberOrderVO> orderStatus(@PathVariable String orderNo) {
        return Result.ok(memberCardOrderService.status(UserContext.requireUserId(), orderNo));
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}