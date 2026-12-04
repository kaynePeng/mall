package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.AdminCouponIssueReq;
import com.mall.dto.AdminCouponReq;
import com.mall.dto.AdminCouponVO;
import com.mall.security.RequirePerm;
import com.mall.service.marketing.AdminCouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理后台-优惠券")
@RestController
@RequestMapping("/api/admin/coupons")
@RequirePerm("mall:coupon")
public class AdminCouponController {

    private final AdminCouponService adminCouponService;

    public AdminCouponController(AdminCouponService adminCouponService) {
        this.adminCouponService = adminCouponService;
    }

    @Operation(summary = "优惠券模板列表")
    @GetMapping
    public Result<List<AdminCouponVO>> list() {
        return Result.ok(adminCouponService.list());
    }

    @Operation(summary = "新增或编辑优惠券模板")
    @PostMapping
    public Result<Long> save(@Valid @RequestBody AdminCouponReq req) {
        return Result.ok(adminCouponService.save(req));
    }

    @Operation(summary = "启用/停用优惠券模板")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminCouponService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除优惠券模板")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminCouponService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "发放优惠券")
    @PostMapping("/{id}/issue")
    public Result<Integer> issue(@PathVariable Long id, @RequestBody(required = false) AdminCouponIssueReq req) {
        return Result.ok(adminCouponService.issue(id, req));
    }
}
