package com.mall.service.order.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.common.enums.CouponStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.common.enums.PayChannel;
import com.mall.dto.order.AdminOrderItemVO;
import com.mall.dto.order.AdminOrderRemarkReq;
import com.mall.dto.order.AdminOrderVO;
import com.mall.dto.order.AdminShipReq;
import com.mall.dto.order.OrderShipment;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.order.OrderPromotion;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.order.OrderPromotionMapper;
import com.mall.mapper.marketing.SeckillActivityMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.notify.SubscribeMessageService;
import com.mall.service.order.AdminOrderService;
import com.mall.service.points.PointsService;
import com.mall.support.ExcelColumn;
import com.mall.support.ExcelExporter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminOrderServiceImpl implements AdminOrderService {


    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final UserCouponMapper couponMapper;
    private final SeckillActivityMapper seckillMapper;
    private final OrderPromotionMapper promotionMapper;
    private final PointsService pointsService;
    private final SubscribeMessageService subscribeMessageService;

    public PageResult<AdminOrderVO> page(int page, int size, String status, String keyword,
                                         LocalDate startDate, LocalDate endDate) {
        Page<Order> result = orderMapper.selectPage(new Page<>(page, size),
                filter(status, keyword, startDate, endDate));
        List<AdminOrderVO> list = result.getRecords().stream()
                .map(order -> toVO(order, null))
                .toList();
        attachItems(result.getRecords(), list);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), list);
    }

    /** 导出与列表同一套筛选，按 id 倒序取前 ExcelExporter.MAX_ROWS 条，避免一次拉全库 */
    public byte[] exportExcel(String status, String keyword, LocalDate startDate, LocalDate endDate) {
        List<Order> orders = orderMapper.selectPage(new Page<>(1, ExcelExporter.MAX_ROWS),
                        filter(status, keyword, startDate, endDate))
                .getRecords();
        Map<Long, List<OrderItem>> itemMap = orders.isEmpty() ? Map.of()
                : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                        .in(OrderItem::getOrderId, orders.stream().map(Order::getId).toList()))
                .stream().collect(Collectors.groupingBy(OrderItem::getOrderId));

        List<ExcelColumn<Order>> columns = List.of(
                ExcelColumn.of("订单号", Order::getOrderNo),
                ExcelColumn.of("下单时间", Order::getCreateTime),
                ExcelColumn.of("状态", order -> statusText(order.getStatus())),
                ExcelColumn.of("收货人", Order::getReceiverName),
                ExcelColumn.of("收货电话", Order::getReceiverPhone),
                ExcelColumn.of("收货地址", Order::getReceiverAddress),
                ExcelColumn.of("商品摘要", order -> goodsSummary(itemMap.getOrDefault(order.getId(), List.of()))),
                ExcelColumn.of("商品总额(元)", order -> yuan(order.getTotalAmount())),
                ExcelColumn.of("优惠(元)", order -> yuan(order.getDiscountAmount())),
                ExcelColumn.of("运费(元)", order -> yuan(order.getFreightAmount())),
                ExcelColumn.of("实付(元)", order -> yuan(order.getPayAmount())),
                ExcelColumn.of("已退款(元)", order -> yuan(order.getRefundedAmount())),
                ExcelColumn.of("物流公司", Order::getCompany),
                ExcelColumn.of("物流单号", Order::getTrackingNo),
                ExcelColumn.of("发货时间", Order::getShipTime),
                ExcelColumn.of("支付时间", Order::getPayTime));
        return ExcelExporter.export("订单", columns, orders);
    }

    private static String goodsSummary(List<OrderItem> items) {
        return items.stream()
                .map(item -> item.getGoodsName() + "×" + item.getQuantity())
                .collect(Collectors.joining("；"));
    }

    private LambdaQueryWrapper<Order> filter(String status, String keyword, LocalDate startDate, LocalDate endDate) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(status != null && !status.isBlank(), Order::getStatus, status)
                .ge(startDate != null, Order::getCreateTime, startDate == null ? null : startDate.atStartOfDay())
                .lt(endDate != null, Order::getCreateTime, endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                .orderByDesc(Order::getId);
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(Order::getOrderNo, trimmed)
                    .or().like(Order::getReceiverName, trimmed)
                    .or().like(Order::getReceiverPhone, trimmed));
        }
        return wrapper;
    }

    private static String statusText(String code) {
        for (OrderStatus status : OrderStatus.values()) {
            if (status.getCode().equals(code)) {
                return status.getDesc();
            }
        }
        return code;
    }

    private static BigDecimal yuan(Integer fen) {
        return BigDecimal.valueOf(fen == null ? 0 : fen).movePointLeft(2);
    }

    public AdminOrderVO detail(Long id) {
        Order order = requireOrder(id);
        AdminOrderVO vo = toVO(order, null);
        attachItems(List.of(order), List.of(vo));
        return vo;
    }

    @Override
    public OrderShipment shipment(Long id) {
        Order order = requireOrder(id);
        return new OrderShipment(order.getId(), order.getOrderNo(), order.getCompany(), order.getTrackingNo());
    }

    @Transactional
    public void ship(Long id, AdminShipReq req) {
        Order order = requireOrder(id);
        int updated = orderMapper.update(null, new UpdateWrapper<Order>()
                .eq("id", id)
                .eq("status", OrderStatus.PAID.getCode())
                .set("status", OrderStatus.SHIPPED.getCode())
                .set("company", req.getCompany().trim())
                .set("tracking_no", req.getTrackingNo().trim())
                .set("ship_time", LocalDateTime.now())
                .set("ship_remark", req.getShipRemark() == null ? null : req.getShipRemark().trim()));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL, "仅待发货订单可发货");
        }
        // 通知用刚写入的值，避免再查一次库
        order.setStatus(OrderStatus.SHIPPED.getCode());
        order.setCompany(req.getCompany().trim());
        order.setTrackingNo(req.getTrackingNo().trim());
        order.setShipTime(LocalDateTime.now());
        subscribeMessageService.orderShipped(order);
    }

    @Transactional
    public void close(Long id) {
        Order order = requireOrder(id);
        if (!OrderStatus.UNPAID.getCode().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL, "仅待付款订单可关闭");
        }
        int updated = orderMapper.update(null, new UpdateWrapper<Order>()
                .eq("id", id)
                .eq("status", OrderStatus.UNPAID.getCode())
                .set("status", OrderStatus.CLOSED.getCode())
                .set("close_time", LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL, "订单状态已变化，请刷新后重试");
        }
        orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, id)).forEach(item -> {
            if (item.getSkuId() != null) {
                goodsSkuMapper.restoreStock(item.getSkuId(), item.getQuantity());
            }
        });
        UserCoupon coupon = couponMapper.selectOne(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getOrderId, id).eq(UserCoupon::getStatus, CouponStatus.USED.getCode()).last("limit 1"));
        if (coupon != null) {
            boolean expired = coupon.getEndTime() != null && coupon.getEndTime().isBefore(LocalDateTime.now());
            coupon.setStatus(expired ? CouponStatus.EXPIRED.getCode() : CouponStatus.VALID.getCode());
            coupon.setOrderId(null);
            couponMapper.updateById(coupon);
        }
        OrderPromotion promotion = promotionMapper.selectOne(new LambdaQueryWrapper<OrderPromotion>()
                .eq(OrderPromotion::getOrderId, id).last("limit 1"));
        if (promotion != null) {
            if (promotion.getSeckillId() != null) {
                int qty = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                                .eq(OrderItem::getOrderId, id)).stream()
                        .mapToInt(i -> i.getQuantity() == null ? 0 : i.getQuantity()).sum();
                seckillMapper.restoreStock(promotion.getSeckillId(), qty);
            }
            if (promotion.getPointsUsed() != null && promotion.getPointsUsed() > 0) {
                pointsService.refund(order.getUserId(), promotion.getPointsUsed(), id, "后台关单退回积分");
            }
        }
    }

    @Transactional
    public void remark(Long id, AdminOrderRemarkReq req) {
        requireOrder(id);
        orderMapper.update(null, new UpdateWrapper<Order>()
                .eq("id", id)
                .set("admin_remark", req.getAdminRemark() == null ? null : req.getAdminRemark().trim()));
    }

    private Order requireOrder(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private AdminOrderVO toVO(Order order, List<AdminOrderItemVO> items) {
        AdminOrderVO vo = new AdminOrderVO();
        vo.setId(String.valueOf(order.getId()));
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId() == null ? null : String.valueOf(order.getUserId()));
        vo.setStatus(order.getStatus());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setFreightAmount(order.getFreightAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setRefundedAmount(order.getRefundedAmount());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setRemark(order.getRemark());
        vo.setAdminRemark(order.getAdminRemark());
        vo.setTransactionId(order.getTransactionId());
        vo.setCompany(order.getCompany());
        vo.setTrackingNo(order.getTrackingNo());
        vo.setShipTime(order.getShipTime());
        vo.setShipRemark(order.getShipRemark());
        vo.setCreateTime(order.getCreateTime());
        vo.setPayTime(order.getPayTime());
        // 只有真的付了才显示支付方式，未支付订单不展示
        if (order.getPayTime() != null) {
            vo.setPayChannelText(PayChannel.descOf(order.getPayChannel()));
        }
        vo.setCloseTime(order.getCloseTime());
        vo.setItems(items);
        return vo;
    }

    private void attachItems(List<Order> orders, List<AdminOrderVO> vos) {
        if (orders.isEmpty()) {
            return;
        }
        List<Long> ids = orders.stream().map(Order::getId).toList();
        Map<Long, List<OrderItem>> itemMap = orderItemMapper.selectList(
                        new LambdaQueryWrapper<OrderItem>().in(OrderItem::getOrderId, ids))
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId, Collectors.toList()));
        for (AdminOrderVO vo : vos) {
            vo.setItems(itemMap.getOrDefault(Long.valueOf(vo.getId()), List.of()).stream()
                    .map(this::toItemVO)
                    .toList());
        }
    }

    private AdminOrderItemVO toItemVO(OrderItem item) {
        AdminOrderItemVO vo = new AdminOrderItemVO();
        vo.setGoodsId(item.getGoodsId() == null ? null : String.valueOf(item.getGoodsId()));
        vo.setSkuId(item.getSkuId() == null ? null : String.valueOf(item.getSkuId()));
        vo.setName(item.getGoodsName());
        vo.setSpec(item.getSkuSpec());
        vo.setCover(item.getCover());
        vo.setPrice(item.getPrice());
        vo.setQuantity(item.getQuantity());
        vo.setPayAmount(item.getPayAmount());
        vo.setRefundedAmount(item.getRefundedAmount());
        return vo;
    }
}
