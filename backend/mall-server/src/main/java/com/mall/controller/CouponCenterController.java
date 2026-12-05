package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.marketing.CouponCenterVO;
import com.mall.security.UserContext;
import com.mall.service.coupon.CouponCenterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "领券中心")
@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponCenterController {

    private final CouponCenterService couponCenterService;


    @Operation(summary = "可领取的优惠券列表")
    @GetMapping
    public Result<List<CouponCenterVO>> list() {
        return Result.ok(couponCenterService.list(UserContext.requireUserId()));
    }

    @Operation(summary = "领取优惠券")
    @PostMapping("/{id}/claim")
    public Result<Void> claim(@PathVariable Long id) {
        couponCenterService.claim(UserContext.requireUserId(), id);
        return Result.ok();
    }
}