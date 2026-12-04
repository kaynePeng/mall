package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.AdminAfterSaleAuditReq;
import com.mall.dto.AdminAfterSaleVO;
import com.mall.security.RequirePerm;
import com.mall.service.aftersale.AdminAfterSaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台-售后")
@RestController
@RequestMapping("/api/admin/after-sales")
@RequirePerm("mall:after-sale")
public class AdminAfterSaleController {

    private final AdminAfterSaleService adminAfterSaleService;

    public AdminAfterSaleController(AdminAfterSaleService adminAfterSaleService) {
        this.adminAfterSaleService = adminAfterSaleService;
    }

    @Operation(summary = "售后分页列表")
    @GetMapping
    public Result<PageResult<AdminAfterSaleVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(adminAfterSaleService.page(page, Math.min(Math.max(size, 1), 100), status, keyword));
    }

    @Operation(summary = "售后详情")
    @GetMapping("/{id}")
    public Result<AdminAfterSaleVO> detail(@PathVariable Long id) {
        return Result.ok(adminAfterSaleService.detail(id));
    }

    @Operation(summary = "审核通过")
    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @Valid @RequestBody(required = false) AdminAfterSaleAuditReq req) {
        adminAfterSaleService.approve(id, req == null ? null : req.getRemark());
        return Result.ok();
    }

    @Operation(summary = "审核拒绝")
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody(required = false) AdminAfterSaleAuditReq req) {
        adminAfterSaleService.reject(id, req == null ? null : req.getRemark());
        return Result.ok();
    }

    @Operation(summary = "确认收到退货")
    @PostMapping("/{id}/receive")
    public Result<Void> receive(@PathVariable Long id, @Valid @RequestBody(required = false) AdminAfterSaleAuditReq req) {
        adminAfterSaleService.receive(id, req == null ? null : req.getRemark());
        return Result.ok();
    }

    @Operation(summary = "登记已退款")
    @PostMapping("/{id}/refund")
    public Result<Void> refund(@PathVariable Long id, @Valid @RequestBody(required = false) AdminAfterSaleAuditReq req) {
        adminAfterSaleService.refund(id, req == null ? null : req.getRemark());
        return Result.ok();
    }
}
