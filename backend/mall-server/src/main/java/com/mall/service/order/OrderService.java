package com.mall.service.order;

import com.mall.common.PageResult;
import com.mall.dto.order.FreightRuleVO;
import com.mall.dto.order.OrderCreateReq;
import com.mall.dto.order.OrderPreviewReq;
import com.mall.dto.order.OrderPreviewVO;
import com.mall.dto.order.OrderShipment;
import com.mall.dto.order.OrderVO;

/**
 * 订单域：金额与库存一律服务端计算，状态只允许经本接口的方法流转。
 */
public interface OrderService {

    OrderVO create(Long userId, OrderCreateReq req);

    /** 结算预览：与 create 共用一套金额算法，不落库、不扣库存 */
    OrderPreviewVO preview(Long userId, OrderPreviewReq req);

    PageResult<OrderVO> page(Long userId, String status, int page, int pageSize);

    OrderVO detail(Long userId, Long id);

    /** 物流模块入参：只取发货需要的字段，物流域不直接查 orders 表 */
    OrderShipment shipment(Long userId, Long id);

    /** 运费规则：前端结算页按商品金额预估运费，实收金额仍由下单接口计算。 */
    FreightRuleVO freightRule();

    void cancel(Long userId, Long id);

    void confirmReceipt(Long userId, Long id);

    /** 支付回调专用：仅由 PayService 在校验通过后调用。 */
    void markPaid(Long orderId, String transactionId);

    /** 定时任务专用：关闭超时未支付订单，返回关闭条数。 */
    int closeTimeoutOrders();
}
