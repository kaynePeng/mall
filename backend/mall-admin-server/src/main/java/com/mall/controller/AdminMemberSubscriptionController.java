package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.member.MemberRevenueVO;
import com.mall.dto.member.MemberSubscriptionVO;
import com.mall.security.RequirePerm;
import com.mall.service.member.AdminMemberSubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台-会员订阅")
@RestController
@RequestMapping("/api/admin/member-subscriptions")
@RequirePerm("mall:member")
@RequiredArgsConstructor
public class AdminMemberSubscriptionController {

    private final AdminMemberSubscriptionService adminMemberSubscriptionService;

    @Operation(summary = "订阅列表")
    @GetMapping
    public Result<PageResult<MemberSubscriptionVO>> page(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String keyword) {
        return Result.ok(adminMemberSubscriptionService.page(page, Math.min(size, 100), status, keyword));
    }

    @Operation(summary = "收款汇总")
    @GetMapping("/revenue")
    public Result<MemberRevenueVO> revenue() {
        return Result.ok(adminMemberSubscriptionService.revenue());
    }
}