package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.user.AddressReq;
import com.mall.dto.user.AddressVO;
import com.mall.dto.user.BirthdayReq;
import com.mall.dto.marketing.CouponVO;
import com.mall.dto.goods.GoodsVO;
import com.mall.dto.user.UserVO;
import com.mall.dto.user.UserAssetsVO;
import com.mall.dto.user.PointsLogVO;
import com.mall.dto.member.MemberLevelRuleVO;
import com.mall.security.UserContext;
import com.mall.service.member.MemberLevelRuleService;
import com.mall.service.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import java.util.List;

@Tag(name = "用户")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final MemberLevelRuleService memberLevelRuleService;

    @Operation(summary = "会员等级规则（会员页展示门槛与权益）")
    @GetMapping("/member/levels")
    public Result<List<MemberLevelRuleVO>> memberLevels() {
        return Result.ok(memberLevelRuleService.list());
    }


    @Operation(summary = "用户资料")
    @GetMapping("/profile")
    public Result<UserVO> profile() {
        return Result.ok(userService.profile(UserContext.requireUserId()));
    }

    @Operation(summary = "设置生日（付费会员生日礼用）")
    @PostMapping("/birthday")
    public Result<Void> updateBirthday(@RequestBody @Valid BirthdayReq req) {
        userService.updateBirthday(UserContext.requireUserId(), req.getBirthday());
        return Result.ok();
    }

    @Operation(summary = "用户资产：积分与可用券数")
    @GetMapping("/assets")
    public Result<UserAssetsVO> assets() {
        return Result.ok(userService.assets(UserContext.requireUserId()));
    }

    @Operation(summary = "积分流水")
    @GetMapping("/points/logs")
    public Result<List<PointsLogVO>> pointsLogs() {
        return Result.ok(userService.pointsLogs(UserContext.requireUserId()));
    }

    @Operation(summary = "收货地址列表")
    @GetMapping("/address/list")
    public Result<List<AddressVO>> listAddresses() {
        return Result.ok(userService.listAddresses(UserContext.requireUserId()));
    }

    @Operation(summary = "收货地址详情")
    @GetMapping("/address/{id}")
    public Result<AddressVO> detailAddress(@PathVariable Long id) {
        return Result.ok(userService.detailAddress(UserContext.requireUserId(), id));
    }

    @Operation(summary = "新增或修改收货地址")
    @PostMapping("/address/save")
    public Result<AddressVO> saveAddress(@RequestBody @Valid AddressReq req) {
        return Result.ok(userService.saveAddress(UserContext.requireUserId(), req));
    }

    @Operation(summary = "删除收货地址")
    @DeleteMapping("/address/{id}")
    public Result<Void> deleteAddress(@PathVariable Long id) {
        userService.deleteAddress(UserContext.requireUserId(), id);
        return Result.ok();
    }

    @Operation(summary = "优惠券列表")
    @GetMapping("/coupon/list")
    public Result<List<CouponVO>> listCoupons(@RequestParam(required = false) String status) {
        return Result.ok(userService.listCoupons(UserContext.requireUserId(), status));
    }

    @Operation(summary = "是否已收藏")
    @GetMapping("/favorite/check")
    public Result<Boolean> checkFavorite(@RequestParam Long goodsId) {
        return Result.ok(userService.isFavorited(UserContext.requireUserId(), goodsId));
    }

    @Operation(summary = "收藏商品")
    @PostMapping("/favorite/{goodsId}")
    public Result<Void> favorite(@PathVariable Long goodsId) {
        userService.favorite(UserContext.requireUserId(), goodsId);
        return Result.ok();
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/favorite/{goodsId}")
    public Result<Void> unfavorite(@PathVariable Long goodsId) {
        userService.unfavorite(UserContext.requireUserId(), goodsId);
        return Result.ok();
    }

    @Operation(summary = "收藏列表")
    @GetMapping("/favorite/list")
    public Result<PageResult<GoodsVO>> listFavorites(@RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(userService.pageFavorites(UserContext.requireUserId(), page, Math.min(pageSize, 100)));
    }
}
