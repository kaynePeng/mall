package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.order.AdminOrderRemarkReq;
import com.mall.dto.order.AdminOrderVO;
import com.mall.dto.order.AdminShipReq;
import com.mall.dto.order.OrderTraceListVO;
import com.mall.express.OrderTraceService;
import com.mall.security.RequirePerm;
import com.mall.service.order.AdminOrderService;
import com.mall.support.ExcelResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "管理后台-订单")
@RestController
@RequestMapping("/api/admin/orders")
@RequirePerm("mall:order")
@RequiredArgsConstructor
public class AdminOrderController {

    private final AdminOrderService adminOrderService;
    private final OrderTraceService orderTraceService;


    @Operation(summary = "订单分页列表")
    @GetMapping
    public Result<PageResult<AdminOrderVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.ok(adminOrderService.page(page, Math.min(Math.max(size, 1), 100),
                status, keyword, startDate, endDate));
    }

    @Operation(summary = "导出订单 Excel（按当前筛选条件）")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ExcelResponse.of(adminOrderService.exportExcel(status, keyword, startDate, endDate),
                "订单导出_" + LocalDate.now());
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<AdminOrderVO> detail(@PathVariable Long id) {
        return Result.ok(adminOrderService.detail(id));
    }

    @Operation(summary = "订单发货")
    @PutMapping("/{id}/ship")
    public Result<Void> ship(@PathVariable Long id, @Valid @RequestBody AdminShipReq req) {
        adminOrderService.ship(id, req);
        return Result.ok();
    }

    @Operation(summary = "关闭待付款订单")
    @PutMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        adminOrderService.close(id);
        return Result.ok();
    }

    @Operation(summary = "保存后台备注")
    @PutMapping("/{id}/remark")
    public Result<Void> remark(@PathVariable Long id, @Valid @RequestBody AdminOrderRemarkReq req) {
        adminOrderService.remark(id, req);
        return Result.ok();
    }

    @Operation(summary = "物流轨迹（只读缓存）")
    @GetMapping("/{id}/traces")
    public Result<OrderTraceListVO> traces(@PathVariable Long id) {
        return Result.ok(orderTraceService.cached(adminOrderService.shipment(id)));
    }

    @Operation(summary = "手动刷新物流轨迹（强制回源一次）")
    @PostMapping("/{id}/traces/refresh")
    public Result<OrderTraceListVO> refreshTraces(@PathVariable Long id) {
        return Result.ok(orderTraceService.refresh(adminOrderService.shipment(id)));
    }
}
