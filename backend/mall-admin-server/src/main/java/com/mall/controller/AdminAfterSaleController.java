package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.order.AdminAfterSaleAuditReq;
import com.mall.dto.order.AdminAfterSaleRefundReq;
import com.mall.dto.order.AdminAfterSaleShipReq;
import com.mall.dto.order.AdminAfterSaleVO;
import com.mall.security.RequirePerm;
import com.mall.service.aftersale.AdminAfterSaleService;
import com.mall.support.ExcelResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "管理后台-售后")
@RestController
@RequestMapping("/api/admin/after-sales")
@RequirePerm("mall:after-sale")
@RequiredArgsConstructor
public class AdminAfterSaleController {

    private final AdminAfterSaleService adminAfterSaleService;


    @Operation(summary = "售后分页列表")
    @GetMapping
    public Result<PageResult<AdminAfterSaleVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(adminAfterSaleService.page(page, Math.min(Math.max(size, 1), 100), status, keyword));
    }

    @Operation(summary = "导出售后 Excel（按当前筛选条件）")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String status,
                                         @RequestParam(required = false) String keyword) {
        return ExcelResponse.of(adminAfterSaleService.exportExcel(status, keyword),
                "售后导出_" + LocalDate.now());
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

    @Operation(summary = "换货发货")
    @PostMapping("/{id}/exchange-ship")
    public Result<Void> exchangeShip(@PathVariable Long id, @Valid @RequestBody AdminAfterSaleShipReq req) {
        adminAfterSaleService.exchangeShip(id, req.getCompany(), req.getTrackingNo(), req.getRemark());
        return Result.ok();
    }

    @Operation(summary = "退款（默认原路退回微信，offline=true 为线下登记；amount 可改小，差额记为减免）")
    @PostMapping("/{id}/refund")
    public Result<Void> refund(@PathVariable Long id, @Valid @RequestBody(required = false) AdminAfterSaleRefundReq req) {
        adminAfterSaleService.refund(id, req == null ? null : req.getRemark(),
                req != null && Boolean.TRUE.equals(req.getOffline()),
                req == null ? null : req.getAmount());
        return Result.ok();
    }

    @Operation(summary = "查询微信退款结果（退款中的单，回调没到时的兜底）")
    @PostMapping("/{id}/refund-query")
    public Result<AdminAfterSaleVO> refundQuery(@PathVariable Long id) {
        return Result.ok(adminAfterSaleService.refreshRefund(id));
    }
}
