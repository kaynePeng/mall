package com.mall.service.order.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.CouponStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.common.enums.PayChannel;
import com.mall.common.PageResult;
import com.mall.dto.user.AddressVO;
import com.mall.dto.user.MemberLevelVO;
import com.mall.dto.order.FreightRuleVO;
import com.mall.dto.order.OrderCreateReq;
import com.mall.dto.order.OrderItemReq;
import com.mall.dto.order.OrderItemVO;
import com.mall.dto.order.OrderPreviewReq;
import com.mall.dto.order.OrderPreviewVO;
import com.mall.dto.order.OrderShipment;
import com.mall.dto.order.OrderVO;
import com.mall.entity.user.Address;
import com.mall.entity.order.Cart;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.GoodsSku;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.order.OrderPromotion;
import com.mall.entity.goods.Review;
import com.mall.entity.member.MemberPlan;
import com.mall.entity.marketing.SeckillActivity;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.user.AddressMapper;
import com.mall.mapper.order.CartMapper;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.order.OrderPromotionMapper;
import com.mall.mapper.goods.ReviewMapper;
import com.mall.mapper.marketing.SeckillActivityMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.service.order.OrderService;
import com.mall.service.points.PointsService;
import com.mall.service.member.MemberLevelService;
import com.mall.service.member.MemberSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单域：金额与库存一律服务端计算，状态只允许经本类的方法流转。
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);
    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final AddressMapper addressMapper;
    private final UserCouponMapper couponMapper;
    private final CartMapper cartMapper;
    private final ReviewMapper reviewMapper;
    private final SeckillActivityMapper seckillMapper;
    private final OrderPromotionMapper promotionMapper;
    private final PointsService pointsService;
    private final MemberLevelService memberLevelService;
    private final MemberSubscriptionService memberSubscriptionService;

    @Value("${app.order.unpaid-timeout-minutes:30}")
    private long unpaidTimeoutMinutes;

    /** 1 积分抵多少分（默认 1 分，即 100 积分 = 1 元） */
    @Value("${app.order.points-per-fen:1}")
    private int pointsPerFen;

    /** 单笔积分最多抵扣订单金额的百分比（默认 50） */
    @Value("${app.order.max-points-discount-percent:50}")
    private int maxPointsDiscountPercent;

    /** 固定运费（分），默认 8 元 */
    @Value("${app.order.freight-fee:800}")
    private int freightFee;

    /** 免邮门槛（分），商品金额达到即免运费，默认 99 元 */
    @Value("${app.order.free-freight-threshold:9900}")
    private int freeFreightThreshold;

    @Transactional
    public OrderVO create(Long userId, OrderCreateReq req) {
        Address address = addressMapper.selectById(req.getAddressId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_ADDRESS_REQUIRED);
        }

        Quote quote = quote(userId, req.getItems(), req.getCouponId(), req.getSeckillId(),
                Boolean.TRUE.equals(req.getUsePoints()));
        List<OrderItem> items = quote.items();
        SeckillActivity seckill = quote.seckill();

        Order order = new Order();
        order.setOrderNo(generateOrderNo(userId));
        order.setUserId(userId);
        order.setStatus(OrderStatus.UNPAID.getCode());
        order.setTotalAmount(quote.totalAmount());
        order.setDiscountAmount(quote.discountAmount());
        order.setFreightAmount(quote.freight());
        order.setPayAmount(quote.payAmount());
        order.setReceiverName(address.getName());
        order.setReceiverPhone(address.getPhone());
        order.setReceiverAddress(address.getProvince() + address.getCity() + address.getDistrict() + address.getDetail());
        order.setRemark(req.getRemark());
        orderMapper.insert(order);

        if (quote.pointsUsed() > 0) {
            pointsService.deduct(userId, quote.pointsUsed(), order.getId(), "下单积分抵扣");
        }
        if (seckill != null) {
            if (seckillMapper.deductStock(seckill.getId(), req.getItems().get(0).getQuantity(), LocalDateTime.now()) == 0) {
                throw new BusinessException(ErrorCode.GOODS_STOCK_NOT_ENOUGH, "秒杀库存不足");
            }
        }
        if (seckill != null || quote.pointsUsed() > 0) {
            OrderPromotion promotion = new OrderPromotion();
            promotion.setOrderId(order.getId());
            promotion.setSeckillId(seckill == null ? null : seckill.getId());
            promotion.setPointsUsed(quote.pointsUsed());
            promotion.setPointsDiscount(quote.pointsDiscount());
            promotionMapper.insert(promotion);
        }

        for (OrderItem item : items) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
            if (item.getSkuId() != null) {
                // 并发下 stock 不足会返回 0，抛异常让事务整体回滚
                if (goodsSkuMapper.deductStock(item.getSkuId(), item.getQuantity()) == 0) {
                    throw new BusinessException(ErrorCode.GOODS_STOCK_NOT_ENOUGH, item.getGoodsName() + " 库存不足");
                }
            }
        }

        // 下单成功即把对应购物车行逻辑删除，否则用户下次进购物车还会看到已下单的商品
        for (OrderItem item : items) {
            cartMapper.delete(new LambdaQueryWrapper<Cart>()
                    .eq(Cart::getUserId, userId)
                    .eq(Cart::getGoodsId, item.getGoodsId())
                    .eq(item.getSkuId() != null, Cart::getSkuId, item.getSkuId()));
        }

        UserCoupon coupon = quote.coupon();
        if (coupon != null) {
            coupon.setStatus(CouponStatus.USED.getCode());
            coupon.setOrderId(order.getId());
            couponMapper.updateById(coupon);
        }
        log.info("创建订单 orderNo={} userId={} freight={} payAmount={}", order.getOrderNo(), userId,
                quote.freight(), quote.payAmount());
        return toVO(order, items);
    }

    public OrderPreviewVO preview(Long userId, OrderPreviewReq req) {
        Quote quote = quote(userId, req.getItems(), req.getCouponId(), req.getSeckillId(),
                Boolean.TRUE.equals(req.getUsePoints()));
        OrderPreviewVO vo = new OrderPreviewVO();
        vo.setTotalAmount(quote.totalAmount());
        vo.setMemberDiscount(quote.memberDiscount());
        vo.setCouponDiscount(quote.couponDiscount());
        vo.setPointsUsed(quote.pointsUsed());
        vo.setPointsDiscount(quote.pointsDiscount());
        vo.setFreight(quote.freight());
        vo.setDiscountAmount(quote.discountAmount());
        vo.setPayAmount(quote.payAmount());
        return vo;
    }

    /**
     * 结算金额的唯一算法：create 与 preview 共用，避免确认页显示价与实付价对不上。
     * 只读，不落库、不扣库存、不扣积分。
     */
    private Quote quote(Long userId, List<OrderItemReq> lines, Long couponId, Long seckillId, boolean usePoints) {
        SeckillActivity seckill = null;
        if (seckillId != null) {
            if (lines.size() != 1) {
                throw new BusinessException(ErrorCode.ORDER_SECKILL_UNAVAILABLE, "秒杀订单只能包含一个商品");
            }
            seckill = seckillMapper.selectById(seckillId);
            LocalDateTime now = LocalDateTime.now();
            if (seckill == null || seckill.getStatus() == null || seckill.getStatus() != 1
                    || now.isBefore(seckill.getStartTime()) || now.isAfter(seckill.getEndTime())) {
                throw new BusinessException(ErrorCode.ORDER_SECKILL_UNAVAILABLE);
            }
        }

        List<OrderItem> items = new ArrayList<>();
        int totalAmount = 0;
        for (OrderItemReq line : lines) {
            Goods goods = goodsMapper.selectById(line.getGoodsId());
            if (goods == null || goods.getStatus() == null || goods.getStatus() != 1) {
                throw new BusinessException(ErrorCode.GOODS_NOT_FOUND);
            }
            GoodsSku sku = null;
            if (line.getSkuId() != null) {
                sku = goodsSkuMapper.selectById(line.getSkuId());
                if (sku == null || !sku.getGoodsId().equals(goods.getId())) {
                    throw new BusinessException(ErrorCode.SKU_NOT_FOUND);
                }
            }
            int price = sku != null ? sku.getPrice() : goods.getPrice();
            int quantity = line.getQuantity();
            if (seckill != null) {
                if (!seckill.getGoodsId().equals(goods.getId())
                        || (seckill.getSkuId() != null && !seckill.getSkuId().equals(line.getSkuId()))) {
                    throw new BusinessException(ErrorCode.ORDER_SECKILL_UNAVAILABLE, "秒杀商品或规格不匹配");
                }
                if (seckill.getStock() == null || seckill.getStock() < quantity) {
                    throw new BusinessException(ErrorCode.GOODS_STOCK_NOT_ENOUGH, "秒杀库存不足");
                }
                int occupied = promotionMapper.countUserSeckill(userId, seckill.getId());
                if (occupied + quantity > seckill.getPerUserLimit()) {
                    throw new BusinessException(ErrorCode.ORDER_SECKILL_LIMIT);
                }
                price = seckill.getSeckillPrice();
            }
            if (sku != null && (sku.getStock() == null || sku.getStock() < quantity)) {
                throw new BusinessException(ErrorCode.GOODS_STOCK_NOT_ENOUGH, goods.getName() + " 库存不足");
            }
            totalAmount += price * quantity;

            OrderItem item = new OrderItem();
            item.setGoodsId(goods.getId());
            item.setSkuId(sku == null ? null : sku.getId());
            item.setGoodsName(goods.getName());
            item.setSkuSpec(sku == null ? null : sku.getSpec());
            item.setCover(goods.getCover());
            item.setPrice(price);
            item.setQuantity(quantity);
            items.add(item);
        }

        // 会员权益：按当前等级折扣、免邮；秒杀价不再叠加会员折扣，避免活动价被二次打折
        int memberDiscount = 0;
        int memberFreeShipping = 0;
        if (seckill == null) {
            MemberLevelVO level = memberLevelService.current(userId);
            int rate = level == null || level.getDiscountRate() == null ? 100
                    : Math.max(1, Math.min(100, level.getDiscountRate()));
            memberDiscount = totalAmount - totalAmount * rate / 100;
            memberFreeShipping = level != null && Integer.valueOf(1).equals(level.getFreeShipping()) ? 1 : 0;
        }

        int couponDiscount = 0;
        UserCoupon coupon = null;
        if (couponId != null) {
            coupon = couponMapper.selectById(couponId);
            LocalDateTime now = LocalDateTime.now();
            if (coupon == null || !coupon.getUserId().equals(userId)) {
                throw new BusinessException(ErrorCode.ORDER_AMOUNT_ILLEGAL, "优惠券不可用");
            }
            if (!CouponStatus.VALID.getCode().equals(coupon.getStatus()) || coupon.getEndTime().isBefore(now)
                    || coupon.getStartTime().isAfter(now)) {
                throw new BusinessException(ErrorCode.ORDER_AMOUNT_ILLEGAL, "优惠券已失效");
            }
            if (totalAmount < coupon.getThreshold()) {
                throw new BusinessException(ErrorCode.ORDER_AMOUNT_ILLEGAL, "未达到优惠券使用门槛");
            }
            couponDiscount = coupon.getDiscount();
        }
        int afterCoupon = Math.max(0, totalAmount - memberDiscount - couponDiscount);
        int pointsUsed = 0;
        int pointsDiscount = 0;
        if (usePoints) {
            // 抵扣上限与兑换比例来自配置，改规则只需改 application.yml 或环境变量
            int percent = Math.max(0, Math.min(100, maxPointsDiscountPercent));
            int maxDiscount = afterCoupon * percent / 100;
            int rate = Math.max(1, pointsPerFen);
            pointsUsed = Math.min(pointsService.balance(userId), maxDiscount / rate);
            pointsDiscount = Math.min(maxDiscount, pointsUsed * rate);
        }
        // 运费按商品金额（未扣优惠）判断是否包邮，会员等级免邮优先；券门槛也用商品金额，运费不参与抵扣
        // 付费会员卡与等级是双轨：免邮取或，折扣仍只认等级，秒杀价也不再叠加
        MemberPlan card = memberSubscriptionService.activePlan(userId);
        int cardFreeShipping = card != null && Integer.valueOf(1).equals(card.getFreeShipping()) ? 1 : 0;
        int freight = memberFreeShipping == 1 || cardFreeShipping == 1 || totalAmount >= freeFreightThreshold
                ? 0 : Math.max(0, freightFee);
        int goodsPay = Math.max(0, afterCoupon - pointsDiscount);
        int payAmount = goodsPay + freight;

        // 券与积分优惠按行金额占比分摊到行实付，尾差留给最后一行，保证行实付之和等于商品实付（不含运费）
        int allocated = 0;
        for (int i = 0; i < items.size(); i++) {
            OrderItem item = items.get(i);
            int lineAmount = item.getPrice() * item.getQuantity();
            int share = totalAmount <= 0 ? 0 : (int) ((long) lineAmount * goodsPay / totalAmount);
            int linePay = i == items.size() - 1 ? goodsPay - allocated : share;
            item.setPayAmount(linePay);
            item.setRefundedAmount(0);
            allocated += linePay;
        }
        return new Quote(items, seckill, coupon, totalAmount, memberDiscount, couponDiscount,
                memberDiscount + couponDiscount + pointsDiscount, pointsUsed, pointsDiscount, freight, payAmount);
    }

    /** 一次结算的中间结果：preview 只读它，create 据此落库 */
    private record Quote(List<OrderItem> items, SeckillActivity seckill, UserCoupon coupon,
                         int totalAmount, int memberDiscount, int couponDiscount, int discountAmount,
                         int pointsUsed, int pointsDiscount, int freight, int payAmount) {
    }

    public FreightRuleVO freightRule() {
        FreightRuleVO vo = new FreightRuleVO();
        vo.setFee(Math.max(0, freightFee));
        vo.setFreeThreshold(Math.max(0, freeFreightThreshold));
        return vo;
    }

    public PageResult<OrderVO> page(Long userId, String status, int page, int pageSize) {
        Page<Order> result = orderMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getUserId, userId)
                        .eq(status != null && !status.isBlank(), Order::getStatus, status)
                        .orderByDesc(Order::getId));
        List<OrderVO> list = result.getRecords().stream().map(o -> toVO(o, listItems(o.getId()))).toList();
        return PageResult.of(result.getTotal(), page, pageSize, list);
    }

    public OrderVO detail(Long userId, Long id) {
        Order order = requireOwned(userId, id);
        return toVO(order, listItems(id));
    }

    @Override
    public OrderShipment shipment(Long userId, Long id) {
        Order order = requireOwned(userId, id);
        return new OrderShipment(order.getId(), order.getOrderNo(), order.getCompany(), order.getTrackingNo());
    }

    @Transactional
    public void cancel(Long userId, Long id) {
        Order order = requireOwned(userId, id);
        if (!OrderStatus.UNPAID.getCode().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL);
        }
        close(order);
    }

    /** 发货由运营端触发，会员端只做确认收货 */
    @Transactional
    public void confirmReceipt(Long userId, Long id) {
        Order order = requireOwned(userId, id);
        if (!OrderStatus.SHIPPED.getCode().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL);
        }
        // 条件更新兜住重复点击：只有第一次能把 shipped 改成 completed，同时落完成时间供售后算时效
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, id)
                .eq(Order::getStatus, OrderStatus.SHIPPED.getCode())
                .set(Order::getStatus, OrderStatus.COMPLETED.getCode())
                .set(Order::getCompletedAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL);
        }
    }

    /** 支付成功后由支付回调调用：只改状态与支付信息，库存已在创建订单时扣过 */
    @Transactional
    public void markPaid(Long orderId, String transactionId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            return;
        }
        if (OrderStatus.CLOSED.getCode().equals(order.getStatus())) {
            // 渠道侧延迟支付：订单已超时关闭却收到成功通知，钱已收但货已释放，需人工退款
            log.error("订单已关闭却收到支付成功通知，需人工退款 orderId={} transactionId={}", orderId, transactionId);
            return;
        }
        // 条件更新兜住并发重复回调：微信会重试，只有第一次能把 unpaid 改成 paid
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getStatus, OrderStatus.UNPAID.getCode())
                .set(Order::getStatus, OrderStatus.PAID.getCode())
                .set(Order::getTransactionId, transactionId)
                .set(Order::getPayTime, LocalDateTime.now()));
        if (updated == 0) {
            return;
        }
        // 支付成功按实付金额累计成长值并赠送积分：基础 1 元 = 1 积分，再按当前会员等级放大
        int baseGrowth = memberLevelService.growthForPayment(order.getPayAmount());
        int earnedPoints = memberLevelService.pointsForPayment(order.getUserId(), baseGrowth);
        pointsService.earn(order.getUserId(), earnedPoints, orderId, "支付成功赠送积分");
        memberLevelService.addGrowth(order.getUserId(), baseGrowth);
        for (OrderItem item : listItems(orderId)) {
            Goods goods = goodsMapper.selectById(item.getGoodsId());
            if (goods != null) {
                goods.setSales((goods.getSales() == null ? 0 : goods.getSales()) + item.getQuantity());
                goodsMapper.updateById(goods);
            }
        }
    }

    /** 未支付超时关闭，定时任务调用 */
    @Transactional
    public int closeTimeoutOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(unpaidTimeoutMinutes);
        List<Order> rows = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.UNPAID.getCode())
                .lt(Order::getCreateTime, deadline));
        int closed = 0;
        for (Order order : rows) {
            if (close(order)) {
                closed++;
            }
        }
        return closed;
    }

    /** 条件更新兜住取消与超时关单的并发，同一个订单只回补一次库存与积分 */
    private boolean close(Order order) {
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.UNPAID.getCode())
                .set(Order::getStatus, OrderStatus.CLOSED.getCode())
                .set(Order::getCloseTime, LocalDateTime.now()));
        if (updated == 0) {
            return false;
        }
        for (OrderItem item : listItems(order.getId())) {
            if (item.getSkuId() != null) {
                goodsSkuMapper.restoreStock(item.getSkuId(), item.getQuantity());
            }
        }
        // 订单关闭后释放优惠券，避免被占死；券本身已过期就不再放回可用
        UserCoupon coupon = couponMapper.selectOne(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getOrderId, order.getId())
                .eq(UserCoupon::getStatus, CouponStatus.USED.getCode())
                .last("limit 1"));
        if (coupon != null) {
            boolean expired = coupon.getEndTime() != null && coupon.getEndTime().isBefore(LocalDateTime.now());
            coupon.setStatus(expired ? CouponStatus.EXPIRED.getCode() : CouponStatus.VALID.getCode());
            coupon.setOrderId(null);
            couponMapper.updateById(coupon);
        }
        OrderPromotion promotion = promotionMapper.selectOne(new LambdaQueryWrapper<OrderPromotion>()
                .eq(OrderPromotion::getOrderId, order.getId()).last("limit 1"));
        if (promotion != null) {
            if (promotion.getSeckillId() != null) {
                int qty = listItems(order.getId()).stream()
                        .mapToInt(i -> i.getQuantity() == null ? 0 : i.getQuantity()).sum();
                seckillMapper.restoreStock(promotion.getSeckillId(), qty);
            }
            if (promotion.getPointsUsed() != null && promotion.getPointsUsed() > 0) {
                pointsService.refund(order.getUserId(), promotion.getPointsUsed(), order.getId(), "订单关闭退回积分");
            }
        }
        return true;
    }

    private Order requireOwned(Long userId, Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private List<OrderItem> listItems(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getId));
    }

    private OrderVO toVO(Order order, List<OrderItem> items) {
        OrderVO vo = new OrderVO();
        vo.setId(String.valueOf(order.getId()));
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(order.getStatus());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setFreightAmount(order.getFreightAmount() == null ? 0 : order.getFreightAmount());
        OrderPromotion promotion = promotionMapper.selectOne(new LambdaQueryWrapper<OrderPromotion>()
                .eq(OrderPromotion::getOrderId, order.getId()).last("limit 1"));
        if (promotion != null) {
            vo.setSeckillId(promotion.getSeckillId() == null ? null : String.valueOf(promotion.getSeckillId()));
            vo.setPointsUsed(promotion.getPointsUsed());
            vo.setPointsDiscount(promotion.getPointsDiscount());
        }
        vo.setPayAmount(order.getPayAmount());
        vo.setCreatedAt(order.getCreateTime());
        vo.setPayTime(order.getPayTime());
        // 预支付就写了 channel，但只有真的付了才展示，未支付订单不该显示支付方式
        if (order.getPayTime() != null) {
            vo.setPayChannel(order.getPayChannel());
            vo.setPayChannelText(PayChannel.descOf(order.getPayChannel()));
        }
        vo.setRemark(order.getRemark());
        vo.setCompany(order.getCompany());
        vo.setTrackingNo(order.getTrackingNo());
        vo.setShipTime(order.getShipTime());
        vo.setShipRemark(order.getShipRemark());

        List<OrderItemVO> list = items.stream().map(i -> {
            OrderItemVO itemVO = new OrderItemVO();
            itemVO.setId(String.valueOf(i.getId()));
            itemVO.setGoodsId(String.valueOf(i.getGoodsId()));
            itemVO.setSkuId(i.getSkuId() == null ? null : String.valueOf(i.getSkuId()));
            itemVO.setSpec(i.getSkuSpec());
            itemVO.setName(i.getGoodsName());
            itemVO.setCover(i.getCover());
            itemVO.setPrice(i.getPrice());
            itemVO.setQuantity(i.getQuantity());
            itemVO.setPayAmount(i.getPayAmount());
            itemVO.setRefundedAmount(i.getRefundedAmount());
            return itemVO;
        }).toList();
        Set<Long> reviewedIds = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                        .in(Review::getOrderItemId,
                                items.isEmpty() ? List.of(-1L) : items.stream().map(OrderItem::getId).toList())
                        .select(Review::getOrderItemId))
                .stream().map(Review::getOrderItemId).collect(Collectors.toSet());
        list.forEach(i -> i.setReviewed(reviewedIds.contains(Long.valueOf(i.getId())) ? 1 : 0));
        vo.setItems(list);

        AddressVO address = new AddressVO();
        address.setName(order.getReceiverName());
        address.setPhone(order.getReceiverPhone());
        address.setDetail(order.getReceiverAddress());
        vo.setAddress(address);
        return vo;
    }

    private String generateOrderNo(Long userId) {
        return "M" + LocalDateTime.now().format(NO_FORMAT) + userId + ThreadLocalRandom.current().nextInt(1000, 9999);
    }
}
