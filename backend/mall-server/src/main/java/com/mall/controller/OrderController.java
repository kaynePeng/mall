package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.order.FreightRuleVO;
import com.mall.dto.order.OrderCreateReq;
import com.mall.dto.order.OrderPreviewReq;
import com.mall.dto.order.OrderPreviewVO;
import com.mall.dto.order.OrderTraceListVO;
import com.mall.dto.order.OrderVO;
import com.mall.express.OrderTraceService;
import com.mall.security.UserContext;
import com.mall.service.order.OrderService;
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

@Tag(name = "订单")
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderTraceService orderTraceService;


    @Operation(summary = "创建订单")
    @PostMapping("/create")
    public Result<OrderVO> create(@RequestBody @Valid OrderCreateReq req) {
        return Result.ok(orderService.create(UserContext.requireUserId(), req));
    }

    @Operation(summary = "结算预览：与下单同一套金额算法，不落库")
    @PostMapping("/preview")
    public Result<OrderPreviewVO> preview(@RequestBody @Valid OrderPreviewReq req) {
        return Result.ok(orderService.preview(UserContext.requireUserId(), req));
    }

    @Operation(summary = "运费规则")
    @GetMapping("/freight-rule")
    public Result<FreightRuleVO> freightRule() {
        return Result.ok(orderService.freightRule());
    }

    @Operation(summary = "订单列表")
    @GetMapping("/list")
    public Result<PageResult<OrderVO>> page(@RequestParam(required = false) String status,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(orderService.page(UserContext.requireUserId(), status, page, Math.min(pageSize, 100)));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(UserContext.requireUserId(), id));
    }

    @Operation(summary = "取消未支付订单")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(UserContext.requireUserId(), id);
        return Result.ok();
    }

    @Operation(summary = "确认收货")
    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirmReceipt(UserContext.requireUserId(), id);
        return Result.ok();
    }

    @Operation(summary = "物流轨迹（按需回源，签收后读缓存）")
    @GetMapping("/{id}/traces")
    public Result<OrderTraceListVO> traces(@PathVariable Long id) {
        // 归属校验在订单域做，物流模块只认 OrderShipment
        return Result.ok(orderTraceService.list(orderService.shipment(UserContext.requireUserId(), id)));
    }
}
