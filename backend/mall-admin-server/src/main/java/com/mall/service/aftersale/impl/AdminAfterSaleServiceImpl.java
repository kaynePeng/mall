package com.mall.service.aftersale.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.CouponStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.common.PageResult;
import com.mall.dto.order.AdminAfterSaleVO;
import com.mall.entity.order.AfterSale;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.GoodsSku;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.order.OrderPromotion;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.marketing.SeckillActivityMapper;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.order.OrderPromotionMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.notify.SubscribeMessageService;
import com.mall.service.aftersale.AdminAfterSaleService;
import com.mall.service.member.MemberLevelService;
import com.mall.service.points.PointsService;
import com.mall.support.ExcelColumn;
import com.mall.support.ExcelExporter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminAfterSaleServiceImpl implements AdminAfterSaleService {


    private final AfterSaleMapper afterSaleMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final GoodsMapper goodsMapper;
    private final UserCouponMapper userCouponMapper;
    private final OrderPromotionMapper orderPromotionMapper;
    private final SeckillActivityMapper seckillActivityMapper;
    private final PointsService pointsService;
    private final MemberLevelService memberLevelService;
    private final SubscribeMessageService subscribeMessageService;


    public PageResult<AdminAfterSaleVO> page(int page, int size, String status, String keyword) {
        Page<AfterSale> result = afterSaleMapper.selectPage(new Page<>(page, size), filter(status, keyword));
        List<AdminAfterSaleVO> list = result.getRecords().stream().map(this::toVOWithOrder).toList();
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), list);
    }

    /** 导出与列表同一套筛选，取前 ExcelExporter.MAX_ROWS 条，订单与订单行按 id 批量取，避免逐行查库 */
    public byte[] exportExcel(String status, String keyword) {
        List<AfterSale> records = afterSaleMapper.selectPage(new Page<>(1, ExcelExporter.MAX_ROWS),
                filter(status, keyword)).getRecords();
        Map<Long, Order> orders = loadOrders(records);
        Map<Long, OrderItem> items = loadItems(records);

        List<ExcelColumn<AfterSale>> columns = List.of(
                ExcelColumn.of("售后单号", AfterSale::getAfterSaleNo),
                ExcelColumn.of("订单号", afterSale -> valueOf(orderOf(afterSale, orders), Order::getOrderNo)),
                ExcelColumn.of("类型", afterSale -> typeText(afterSale.getType())),
                ExcelColumn.of("状态", afterSale -> statusText(afterSale.getStatus())),
                ExcelColumn.of("收货人", afterSale -> valueOf(orderOf(afterSale, orders), Order::getReceiverName)),
                ExcelColumn.of("收货电话", afterSale -> valueOf(orderOf(afterSale, orders), Order::getReceiverPhone)),
                ExcelColumn.of("商品", afterSale -> valueOf(itemOf(afterSale, items), OrderItem::getGoodsName)),
                ExcelColumn.of("规格", afterSale -> valueOf(itemOf(afterSale, items), OrderItem::getSkuSpec)),
                ExcelColumn.of("数量", afterSale -> valueOf(itemOf(afterSale, items), OrderItem::getQuantity)),
                ExcelColumn.of("退款金额(元)", afterSale -> yuan(afterSale.getAmount())),
                ExcelColumn.of("原因", AfterSale::getReason),
                ExcelColumn.of("换货物流公司", AfterSale::getExchangeCompany),
                ExcelColumn.of("换货物流单号", AfterSale::getExchangeTrackingNo),
                ExcelColumn.of("换货发货时间", AfterSale::getExchangeShipTime),
                ExcelColumn.of("申请时间", AfterSale::getCreateTime),
                ExcelColumn.of("审核时间", AfterSale::getAuditTime),
                ExcelColumn.of("收货时间", AfterSale::getReturnTime),
                ExcelColumn.of("退款时间", AfterSale::getRefundTime),
                ExcelColumn.of("备注", AfterSale::getAuditRemark));
        return ExcelExporter.export("售后", columns, records);
    }

    private static Order orderOf(AfterSale afterSale, Map<Long, Order> orders) {
        return afterSale.getOrderId() == null ? null : orders.get(afterSale.getOrderId());
    }

    private static OrderItem itemOf(AfterSale afterSale, Map<Long, OrderItem> items) {
        return afterSale.getOrderItemId() == null ? null : items.get(afterSale.getOrderItemId());
    }

    /** 关联的订单/订单行缺失时该格留空，不抛异常 */
    private static <S, V> V valueOf(S source, Function<S, V> getter) {
        return source == null ? null : getter.apply(source);
    }

    private Map<Long, Order> loadOrders(List<AfterSale> records) {
        List<Long> orderIds = records.stream().map(AfterSale::getOrderId)
                .filter(Objects::nonNull).distinct().toList();
        return orderIds.isEmpty() ? Map.of()
                : orderMapper.selectBatchIds(orderIds).stream()
                        .collect(Collectors.toMap(Order::getId, Function.identity()));
    }

    private Map<Long, OrderItem> loadItems(List<AfterSale> records) {
        List<Long> itemIds = records.stream().map(AfterSale::getOrderItemId)
                .filter(Objects::nonNull).distinct().toList();
        return itemIds.isEmpty() ? Map.of()
                : orderItemMapper.selectBatchIds(itemIds).stream()
                        .collect(Collectors.toMap(OrderItem::getId, Function.identity()));
    }

    private LambdaQueryWrapper<AfterSale> filter(String status, String keyword) {
        LambdaQueryWrapper<AfterSale> wrapper = new LambdaQueryWrapper<AfterSale>()
                .eq(status != null && !status.isBlank(), AfterSale::getStatus, status)
                .orderByDesc(AfterSale::getId);
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            List<Long> orderIds = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                            .like(Order::getOrderNo, trimmed))
                    .stream().map(Order::getId).toList();
            wrapper.and(w -> {
                w.like(AfterSale::getAfterSaleNo, trimmed);
                if (!orderIds.isEmpty()) {
                    w.or().in(AfterSale::getOrderId, orderIds);
                }
            });
        }
        return wrapper;
    }

    private static String typeText(String type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case "refund_only" -> "仅退款";
            case "return_refund" -> "退货退款";
            case "exchange" -> "换货";
            default -> type;
        };
    }

    private static String statusText(String code) {
        for (AfterSaleStatus status : AfterSaleStatus.values()) {
            if (status.getCode().equals(code)) {
                return status.getDesc();
            }
        }
        return code;
    }

    private static BigDecimal yuan(Integer fen) {
        return BigDecimal.valueOf(fen == null ? 0 : fen).movePointLeft(2);
    }

    public AdminAfterSaleVO detail(Long id) {
        return toVOWithOrder(require(id));
    }

    @Transactional
    public void approve(Long id, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.PENDING.getCode());
        afterSale.setStatus(AfterSaleStatus.APPROVED.getCode());
        afterSale.setAuditRemark(remark);
        afterSale.setAuditTime(LocalDateTime.now());
        afterSaleMapper.updateById(afterSale);
    }

    @Transactional
    public void reject(Long id, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.PENDING.getCode());
        afterSale.setStatus(AfterSaleStatus.REJECTED.getCode());
        afterSale.setAuditRemark(remark);
        afterSale.setAuditTime(LocalDateTime.now());
        afterSaleMapper.updateById(afterSale);
    }

    /** 确认收到退货：退货退款与换货都走这里，库存只在这里回一次 */
    @Transactional
    public void receive(Long id, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.APPROVED.getCode());
        if (!"return_refund".equals(afterSale.getType()) && !"exchange".equals(afterSale.getType())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "仅退款无需确认收货");
        }
        afterSale.setStatus(AfterSaleStatus.RETURNED.getCode());
        afterSale.setReturnTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);

        for (OrderItem item : refundItems(afterSale)) {
            GoodsSku sku = item.getSkuId() == null ? null : goodsSkuMapper.selectById(item.getSkuId());
            if (sku != null) {
                sku.setStock((sku.getStock() == null ? 0 : sku.getStock()) + item.getQuantity());
                goodsSkuMapper.updateById(sku);
            }
            Goods goods = goodsMapper.selectById(item.getGoodsId());
            if (goods != null) {
                goods.setSales(Math.max(0, (goods.getSales() == null ? 0 : goods.getSales()) - item.getQuantity()));
                goodsMapper.updateById(goods);
            }
        }
    }

    /** 换货发出：原商品已收到（库存已回补），按同规格补发，再扣一次库存并记物流 */
    @Transactional
    public void exchangeShip(Long id, String company, String trackingNo, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.RETURNED.getCode());
        if (!"exchange".equals(afterSale.getType())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "仅换货单可以发货换货");
        }
        for (OrderItem item : refundItems(afterSale)) {
            if (item.getSkuId() != null
                    && goodsSkuMapper.deductStock(item.getSkuId(), item.getQuantity()) == 0) {
                throw new BusinessException(ErrorCode.GOODS_STOCK_NOT_ENOUGH, item.getGoodsName() + " 库存不足，无法换货");
            }
            Goods goods = goodsMapper.selectById(item.getGoodsId());
            if (goods != null) {
                goods.setSales((goods.getSales() == null ? 0 : goods.getSales()) + item.getQuantity());
                goodsMapper.updateById(goods);
            }
        }
        afterSale.setStatus(AfterSaleStatus.EXCHANGED.getCode());
        afterSale.setExchangeCompany(company);
        afterSale.setExchangeTrackingNo(trackingNo);
        afterSale.setExchangeShipTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);
    }

    /** 登记退款结果：真实退款由商户平台手工操作，本系统不伪造支付渠道成功 */
    @Transactional
    public void refund(Long id, String remark) {
        AfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        boolean refundOnlyReady = "refund_only".equals(afterSale.getType()) && AfterSaleStatus.APPROVED.getCode().equals(afterSale.getStatus());
        boolean returnReady = "return_refund".equals(afterSale.getType()) && AfterSaleStatus.RETURNED.getCode().equals(afterSale.getStatus());
        if (!refundOnlyReady && !returnReady) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "当前状态不能登记退款");
        }
        afterSale.setStatus(AfterSaleStatus.REFUNDED.getCode());
        afterSale.setRefundTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);

        // 按本次退款金额累计，累计到应付即整单退完；只有整单退完才终止订单
        Order order = orderMapper.selectById(afterSale.getOrderId());
        if (order == null) {
            return;
        }
        int payAmount = order.getPayAmount() == null ? 0 : order.getPayAmount();
        // 行退款只覆盖商品实付，运费不在行里；商品全部退完时运费一并退回，累计退到应付即整单退完
        int freight = order.getFreightAmount() == null ? 0 : order.getFreightAmount();
        int goodsPay = Math.max(0, payAmount - freight);
        int refunded = order.getRefundedAmount() == null ? 0 : order.getRefundedAmount();
        int amount = Math.max(0, Math.min(afterSale.getAmount() == null ? 0 : afterSale.getAmount(), payAmount - refunded));
        // 行退款只覆盖商品实付，运费不在行里；商品全部退完（整单申请或行累计退满）时运费一并退回
        int goodsRefunded = Math.min(goodsPay, refunded + amount);
        boolean fullRefund = goodsRefunded >= goodsPay;
        order.setRefundedAmount(fullRefund ? payAmount : Math.min(payAmount, refunded + amount));
        if (fullRefund && !OrderStatus.CLOSED.getCode().equals(order.getStatus())) {
            order.setStatus(OrderStatus.CLOSED.getCode());
            order.setCloseTime(LocalDateTime.now());
        }
        orderMapper.updateById(order);

        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            if (item != null) {
                item.setRefundedAmount((item.getRefundedAmount() == null ? 0 : item.getRefundedAmount()) + amount);
                orderItemMapper.updateById(item);
            }
        }
        restoreBenefits(order, afterSale, amount, fullRefund);
        // 通知用退款前的订单号与本次退款金额，发送失败不影响退款登记结果
        subscribeMessageService.orderRefunded(afterSale, order);
    }

    /**
     * 退款后归还/扣回权益：券只在整单退完时放回（本身过期则置为已过期）、下单抵扣的积分按退款占比退回、
     * 支付时赠送的积分与成长值按退款占比扣回（等级不即时下调、由每月结算重算），秒杀库存按退货数量回补。
     */
    private void restoreBenefits(Order order, AfterSale afterSale, int amount, boolean fullRefund) {
        int payAmount = order.getPayAmount() == null ? 0 : order.getPayAmount();
        if (fullRefund) {
            UserCoupon coupon = userCouponMapper.selectOne(new LambdaQueryWrapper<UserCoupon>()
                    .eq(UserCoupon::getOrderId, order.getId())
                    .eq(UserCoupon::getStatus, CouponStatus.USED.getCode())
                    .last("limit 1"));
            if (coupon != null) {
                boolean expired = coupon.getEndTime() != null && coupon.getEndTime().isBefore(LocalDateTime.now());
                coupon.setStatus(expired ? CouponStatus.EXPIRED.getCode() : CouponStatus.VALID.getCode());
                coupon.setOrderId(null);
                userCouponMapper.updateById(coupon);
            }
        }

        // 赠送积分/成长值与 order_promotions 无关，没参与活动的单也要扣回
        int earned = pointsService.earned(order.getUserId(), order.getId());
        pointsService.revoke(order.getUserId(), prorate(earned, amount, payAmount, fullRefund),
                order.getId(), "订单退款扣回赠送积分");
        memberLevelService.revokeGrowth(order.getUserId(),
                prorate(memberLevelService.growthForPayment(payAmount), amount, payAmount, fullRefund));

        OrderPromotion promotion = orderPromotionMapper.selectOne(new LambdaQueryWrapper<OrderPromotion>()
                .eq(OrderPromotion::getOrderId, order.getId()).last("limit 1"));
        if (promotion == null) {
            return;
        }
        if (promotion.getPointsUsed() != null && promotion.getPointsUsed() > 0) {
            pointsService.refund(order.getUserId(),
                    prorate(promotion.getPointsUsed(), amount, payAmount, fullRefund),
                    order.getId(), "订单退款退回抵扣积分");
        }
        if (promotion.getSeckillId() != null) {
            int qty = refundItems(afterSale).stream()
                    .mapToInt(item -> item.getQuantity() == null ? 0 : item.getQuantity())
                    .sum();
            if (qty > 0) {
                seckillActivityMapper.restoreStock(promotion.getSeckillId(), qty);
            }
        }
    }

    /** 按退款金额占订单实付的比例折算；整单退直接用全额，避免四舍五入留尾差 */
    private static int prorate(int base, int amount, int payAmount, boolean fullRefund) {
        if (base <= 0 || amount <= 0) {
            return 0;
        }
        if (fullRefund || payAmount <= 0) {
            return base;
        }
        return (int) Math.min(base, Math.round((double) base * amount / payAmount));
    }

    /** 本次售后涉及的订单行：按行售后只取该行，整单售后取全部行 */
    private List<OrderItem> refundItems(AfterSale afterSale) {
        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            return item == null ? List.of() : List.of(item);
        }
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, afterSale.getOrderId()));
    }

    private AfterSale require(Long id) {
        AfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        return afterSale;
    }

    private AfterSale require(Long id, String expectedStatus) {
        AfterSale afterSale = require(id);
        if (!expectedStatus.equals(afterSale.getStatus())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL);
        }
        return afterSale;
    }

    private AdminAfterSaleVO toVOWithOrder(AfterSale afterSale) {
        Order order = orderMapper.selectById(afterSale.getOrderId());
        AdminAfterSaleVO vo = new AdminAfterSaleVO();
        vo.setId(String.valueOf(afterSale.getId()));
        vo.setAfterSaleNo(afterSale.getAfterSaleNo());
        vo.setOrderId(afterSale.getOrderId() == null ? null : String.valueOf(afterSale.getOrderId()));
        vo.setOrderNo(order == null ? null : order.getOrderNo());
        vo.setOrderStatus(order == null ? null : order.getStatus());
        vo.setOrderPayAmount(order == null ? null : order.getPayAmount());
        vo.setOrderRefundedAmount(order == null ? null : order.getRefundedAmount());
        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            vo.setOrderItemId(String.valueOf(afterSale.getOrderItemId()));
            vo.setItemName(item == null ? null : item.getGoodsName());
            vo.setItemSpec(item == null ? null : item.getSkuSpec());
            vo.setItemQuantity(item == null ? null : item.getQuantity());
        }
        vo.setReceiverName(order == null ? null : order.getReceiverName());
        vo.setReceiverPhone(order == null ? null : order.getReceiverPhone());
        vo.setType(afterSale.getType());
        vo.setReason(afterSale.getReason());
        vo.setDescription(afterSale.getDescription());
        vo.setImages(afterSale.getImages());
        vo.setAmount(afterSale.getAmount());
        vo.setStatus(afterSale.getStatus());
        vo.setExchangeCompany(afterSale.getExchangeCompany());
        vo.setExchangeTrackingNo(afterSale.getExchangeTrackingNo());
        vo.setExchangeShipTime(afterSale.getExchangeShipTime());
        vo.setAuditRemark(afterSale.getAuditRemark());
        vo.setAuditTime(afterSale.getAuditTime());
        vo.setReturnTime(afterSale.getReturnTime());
        vo.setRefundTime(afterSale.getRefundTime());
        vo.setCreateTime(afterSale.getCreateTime());
        return vo;
    }
}
