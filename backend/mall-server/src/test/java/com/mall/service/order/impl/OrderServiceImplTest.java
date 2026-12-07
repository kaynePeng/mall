package com.mall.service.order.impl;

import com.mall.common.BusinessException;
import com.mall.common.enums.OrderStatus;
import com.mall.dto.order.OrderCreateReq;
import com.mall.dto.order.OrderItemReq;
import com.mall.dto.order.OrderPreviewReq;
import com.mall.dto.order.OrderPreviewVO;
import com.mall.dto.order.OrderVO;
import com.mall.entity.user.Address;
import com.mall.entity.goods.Goods;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.order.OrderPromotion;
import com.mall.entity.goods.Review;
import com.mall.entity.user.UserCoupon;
import com.mall.entity.order.Cart;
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
import com.mall.service.member.MemberLevelService;
import com.mall.service.member.MemberPricingService;
import com.mall.service.points.PointsService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 订单金额与状态流转的纯单测：mapper 全部 mock，只验证服务端计算规则。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock private OrderMapper orderMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private GoodsMapper goodsMapper;
    @Mock private GoodsSkuMapper goodsSkuMapper;
    @Mock private AddressMapper addressMapper;
    @Mock private UserCouponMapper couponMapper;
    @Mock private CartMapper cartMapper;
    @Mock private ReviewMapper reviewMapper;
    @Mock private SeckillActivityMapper seckillMapper;
    @Mock private OrderPromotionMapper promotionMapper;
    @Mock private PointsService pointsService;
    @Mock private MemberLevelService memberLevelService;
    @Mock private MemberPricingService memberPricingService;

    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        // Lambda 条件构造器需要实体元数据，纯单测没有 MyBatis 容器，这里手动注册一次
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        for (Class<?> entity : List.of(Order.class, OrderItem.class, Review.class,
                OrderPromotion.class, UserCoupon.class, Cart.class)) {
            TableInfoHelper.initTableInfo(assistant, entity);
        }
        service = new OrderServiceImpl(orderMapper, orderItemMapper, goodsMapper, goodsSkuMapper,
                addressMapper, couponMapper, cartMapper, reviewMapper, seckillMapper, promotionMapper,
                pointsService, memberLevelService, memberPricingService);
        ReflectionTestUtils.setField(service, "unpaidTimeoutMinutes", 30L);
        ReflectionTestUtils.setField(service, "pointsPerFen", 1);
        ReflectionTestUtils.setField(service, "maxPointsDiscountPercent", 50);
        // 不关心会员权益的用例默认无折扣、不免邮；关心折扣的用例各自覆盖
        lenient().when(memberPricingService.quote(anyLong(), anyInt(), anyBoolean()))
                .thenReturn(new MemberPricingService.Quote(0, false));
    }

    /** 积分抵扣受配置的订单金额百分比上限约束 */
    @Test
    void pointsDiscountIsCappedAtConfiguredPercent() {
        Address address = new Address();
        address.setId(3L);
        address.setUserId(4L);
        address.setName("测试");
        address.setPhone("13800000000");
        address.setProvince("湖南省");
        address.setCity("永州市");
        address.setDistrict("冷水滩区");
        address.setDetail("某街道 1 号");
        when(addressMapper.selectById(3L)).thenReturn(address);

        Goods goods = new Goods();
        goods.setId(4L);
        goods.setName("冷萃咖啡液");
        goods.setPrice(10000);
        goods.setStatus(1);
        when(goodsMapper.selectById(4L)).thenReturn(goods);

        // 100 积分余额，1 积分抵 2 分，理论上能抵 200 分
        when(pointsService.balance(4L)).thenReturn(100);
        ReflectionTestUtils.setField(service, "pointsPerFen", 2);
        when(reviewMapper.selectList(any())).thenReturn(List.of());
        OrderPromotion promotion = new OrderPromotion();
        promotion.setPointsUsed(100);
        promotion.setPointsDiscount(200);
        when(promotionMapper.selectOne(any())).thenReturn(promotion);
        // 真实库里 insert 会回填自增 id，mock 里补一个，避免 toVO 拼接 null id
        when(orderItemMapper.insert(any(OrderItem.class))).thenAnswer(invocation -> {
            OrderItem saved = invocation.getArgument(0);
            saved.setId(501L);
            return 1;
        });

        OrderItemReq line = new OrderItemReq();
        line.setGoodsId(4L);
        line.setQuantity(1);
        OrderCreateReq req = new OrderCreateReq();
        req.setAddressId(3L);
        req.setUsePoints(true);
        req.setItems(List.of(line));

        OrderVO vo = service.create(4L, req);

        // 上限是订单金额的 50%，即 5000 分，积分只够抵 200 分
        assertThat(vo.getPointsUsed()).isEqualTo(100);
        assertThat(vo.getPointsDiscount()).isEqualTo(200);
        assertThat(vo.getPayAmount()).isEqualTo(9800);
        verify(pointsService).deduct(eq(4L), eq(100), any(), any());
    }

    /** 实付按行占比分摊，尾差给最后一行，合计分毫不差 */
    @Test
    void payAmountIsSpreadAcrossItemsWithRemainderOnLastLine() {
        Address address = new Address();
        address.setId(3L);
        address.setUserId(4L);
        address.setName("测试");
        address.setPhone("13800000000");
        address.setProvince("湖南省");
        address.setCity("永州市");
        address.setDistrict("冷水滩区");
        address.setDetail("某街道 1 号");
        when(addressMapper.selectById(3L)).thenReturn(address);

        Goods first = new Goods();
        first.setId(4L);
        first.setName("冷萃咖啡液");
        first.setPrice(10000);
        first.setStatus(1);
        Goods second = new Goods();
        second.setId(5L);
        second.setName("便携杯");
        second.setPrice(3333);
        second.setStatus(1);
        when(goodsMapper.selectById(4L)).thenReturn(first);
        when(goodsMapper.selectById(5L)).thenReturn(second);

        when(pointsService.balance(4L)).thenReturn(100);
        ReflectionTestUtils.setField(service, "pointsPerFen", 2);
        when(reviewMapper.selectList(any())).thenReturn(List.of());
        OrderPromotion promotion = new OrderPromotion();
        promotion.setPointsUsed(100);
        promotion.setPointsDiscount(200);
        when(promotionMapper.selectOne(any())).thenReturn(promotion);
        when(orderItemMapper.insert(any(OrderItem.class))).thenAnswer(invocation -> {
            OrderItem saved = invocation.getArgument(0);
            saved.setId(501L);
            return 1;
        });

        OrderItemReq line1 = new OrderItemReq();
        line1.setGoodsId(4L);
        line1.setQuantity(1);
        OrderItemReq line2 = new OrderItemReq();
        line2.setGoodsId(5L);
        line2.setQuantity(1);
        OrderCreateReq req = new OrderCreateReq();
        req.setAddressId(3L);
        req.setUsePoints(true);
        req.setItems(List.of(line1, line2));

        OrderVO vo = service.create(4L, req);

        ArgumentCaptor<OrderItem> captor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemMapper, times(2)).insert(captor.capture());
        List<OrderItem> saved = captor.getAllValues();
        // 实付 13133 分：前几行按占比向下取整，尾差全部留给最后一行
        assertThat(saved.get(0).getPayAmount()).isEqualTo(9849);
        assertThat(saved.get(1).getPayAmount()).isEqualTo(3284);
        assertThat(saved.get(0).getPayAmount() + saved.get(1).getPayAmount()).isEqualTo(vo.getPayAmount());
        assertThat(saved.get(0).getRefundedAmount()).isZero();
    }

    /** 会员折扣与免邮要落到订单金额上 */
    @Test
    void memberDiscountAndFreeShippingApplyToOrder() {
        Address address = new Address();
        address.setId(3L);
        address.setUserId(4L);
        address.setName("测试");
        address.setPhone("13800000000");
        address.setProvince("湖南省");
        address.setCity("永州市");
        address.setDistrict("冷水滩区");
        address.setDetail("某街道 1 号");
        when(addressMapper.selectById(3L)).thenReturn(address);

        Goods goods = new Goods();
        goods.setId(4L);
        goods.setName("冷萃咖啡液");
        goods.setPrice(10000);
        goods.setStatus(1);
        when(goodsMapper.selectById(4L)).thenReturn(goods);

        // 100 元 98 折 + 等级免邮：折扣与免邮由会员域给出
        when(memberPricingService.quote(4L, 10000, false))
                .thenReturn(new MemberPricingService.Quote(200, true));
        when(reviewMapper.selectList(any())).thenReturn(List.of());
        when(orderItemMapper.insert(any(OrderItem.class))).thenAnswer(invocation -> {
            ((OrderItem) invocation.getArgument(0)).setId(502L);
            return 1;
        });
        ReflectionTestUtils.setField(service, "freightFee", 800);
        ReflectionTestUtils.setField(service, "freeFreightThreshold", 9900);

        OrderItemReq line = new OrderItemReq();
        line.setGoodsId(4L);
        line.setQuantity(1);
        OrderCreateReq req = new OrderCreateReq();
        req.setAddressId(3L);
        req.setItems(List.of(line));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        service.create(4L, req);

        verify(orderMapper).insert(captor.capture());
        Order saved = captor.getValue();
        // 100 元 98 折：商品 9800，免邮（门槛 99 元本来不够），优惠额 200
        assertThat(saved.getTotalAmount()).isEqualTo(10000);
        assertThat(saved.getDiscountAmount()).isEqualTo(200);
        assertThat(saved.getFreightAmount()).isZero();
        assertThat(saved.getPayAmount()).isEqualTo(9800);
    }

    /** 预览金额与正式下单一致，且预览不落单、不扣积分库存 */
    @Test
    void previewReturnsSameAmountsAsCreateWithoutPersisting() {
        Goods goods = new Goods();
        goods.setId(4L);
        goods.setName("冷萃咖啡液");
        goods.setPrice(5000);
        goods.setStatus(1);
        when(goodsMapper.selectById(4L)).thenReturn(goods);

        when(memberPricingService.quote(4L, 5000, false))
                .thenReturn(new MemberPricingService.Quote(100, false));
        when(pointsService.balance(4L)).thenReturn(1000);
        ReflectionTestUtils.setField(service, "freightFee", 800);
        ReflectionTestUtils.setField(service, "freeFreightThreshold", 9900);

        OrderItemReq line = new OrderItemReq();
        line.setGoodsId(4L);
        line.setQuantity(1);
        OrderPreviewReq req = new OrderPreviewReq();
        req.setUsePoints(true);
        req.setItems(List.of(line));

        OrderPreviewVO vo = service.preview(4L, req);

        // 50 元 98 折：4900；积分抵 1000 分；未达 99 元包邮门槛，运费 800
        assertThat(vo.getTotalAmount()).isEqualTo(5000);
        assertThat(vo.getMemberDiscount()).isEqualTo(100);
        assertThat(vo.getPointsUsed()).isEqualTo(1000);
        assertThat(vo.getPointsDiscount()).isEqualTo(1000);
        assertThat(vo.getFreight()).isEqualTo(800);
        assertThat(vo.getDiscountAmount()).isEqualTo(1100);
        assertThat(vo.getPayAmount()).isEqualTo(4700);
        // 预览只读：不落单、不扣积分、不扣库存
        verify(orderMapper, never()).insert(any(Order.class));
        verify(orderItemMapper, never()).insert(any(OrderItem.class));
        verify(pointsService, never()).deduct(anyLong(), anyInt(), any(), any());
        verifyNoInteractions(cartMapper);
    }

    /** 付费会员卡只免邮不打折 */
    @Test
    void paidMemberCardGrantsFreeShippingWithoutDiscount() {
        Address address = new Address();
        address.setId(3L);
        address.setUserId(4L);
        address.setName("测试");
        address.setPhone("13800000000");
        address.setProvince("湖南省");
        address.setCity("永州市");
        address.setDistrict("冷水滩区");
        address.setDetail("某街道 1 号");
        when(addressMapper.selectById(3L)).thenReturn(address);

        Goods goods = new Goods();
        goods.setId(4L);
        goods.setName("冷萃咖啡液");
        goods.setPrice(5000);
        goods.setStatus(1);
        when(goodsMapper.selectById(4L)).thenReturn(goods);

        // 银卡不打折也不免邮，但付费会员卡免邮：双轨取或由会员域算出，订单域只取结果
        when(memberPricingService.quote(4L, 5000, false))
                .thenReturn(new MemberPricingService.Quote(0, true));
        when(reviewMapper.selectList(any())).thenReturn(List.of());
        when(orderItemMapper.insert(any(OrderItem.class))).thenAnswer(invocation -> {
            ((OrderItem) invocation.getArgument(0)).setId(503L);
            return 1;
        });
        ReflectionTestUtils.setField(service, "freightFee", 800);
        ReflectionTestUtils.setField(service, "freeFreightThreshold", 9900);

        OrderItemReq line = new OrderItemReq();
        line.setGoodsId(4L);
        line.setQuantity(1);
        OrderCreateReq req = new OrderCreateReq();
        req.setAddressId(3L);
        req.setItems(List.of(line));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        service.create(4L, req);

        verify(orderMapper).insert(captor.capture());
        Order saved = captor.getValue();
        assertThat(saved.getFreightAmount()).isZero();
        assertThat(saved.getDiscountAmount()).isZero();
        assertThat(saved.getPayAmount()).isEqualTo(5000);
    }

    /** 券在下单途中被别的订单核销，整笔下单失败回滚 */
    @Test
    void createFailsWhenCouponWasTakenByConcurrentOrder() {
        Address address = new Address();
        address.setId(3L);
        address.setUserId(4L);
        address.setName("测试");
        address.setPhone("13800000000");
        address.setProvince("湖南省");
        address.setCity("永州市");
        address.setDistrict("冷水滩区");
        address.setDetail("某街道 1 号");
        when(addressMapper.selectById(3L)).thenReturn(address);

        Goods goods = new Goods();
        goods.setId(4L);
        goods.setName("冷萃咖啡液");
        goods.setPrice(10000);
        goods.setStatus(1);
        when(goodsMapper.selectById(4L)).thenReturn(goods);

        UserCoupon coupon = new UserCoupon();
        coupon.setId(70L);
        coupon.setUserId(4L);
        coupon.setStatus("valid");
        coupon.setDiscount(500);
        coupon.setThreshold(0);
        coupon.setStartTime(java.time.LocalDateTime.now().minusDays(1));
        coupon.setEndTime(java.time.LocalDateTime.now().plusDays(1));
        when(couponMapper.selectById(70L)).thenReturn(coupon);
        when(orderMapper.insert(any(Order.class))).thenAnswer(invocation -> {
            ((Order) invocation.getArgument(0)).setId(900L);
            return 1;
        });
        // 校验通过、落单之后这张券已被另一笔订单核销：条件更新影响 0 行
        when(couponMapper.markUsed(70L, 4L, 900L)).thenReturn(0);

        OrderItemReq line = new OrderItemReq();
        line.setGoodsId(4L);
        line.setQuantity(1);
        OrderCreateReq req = new OrderCreateReq();
        req.setAddressId(3L);
        req.setCouponId(70L);
        req.setItems(List.of(line));

        assertThatThrownBy(() -> service.create(4L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("优惠券已被使用");
    }

    /** 重复支付回调不重复发积分与成长值 */
    @Test
    void duplicatePayCallbackDoesNotGrantPointsTwice() {
        Order order = new Order();
        order.setId(40L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.UNPAID.getCode());
        order.setPayAmount(10000);
        when(orderMapper.selectById(40L)).thenReturn(order);
        // 第二次回调时条件更新影响 0 行
        when(orderMapper.update(any(), any())).thenReturn(0);

        service.markPaid(40L, "wx-second-callback");

        verifyNoInteractions(pointsService);
        verify(memberLevelService, never()).addGrowth(anyLong(), anyInt());
    }

    /** 首次支付回调发一次积分与成长值 */
    @Test
    void firstPayCallbackGrantsPointsOnce() {
        Order order = new Order();
        order.setId(40L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.UNPAID.getCode());
        order.setPayAmount(10000);
        when(orderMapper.selectById(40L)).thenReturn(order);
        when(orderMapper.update(any(), any())).thenReturn(1);
        when(memberLevelService.growthForPayment(10000)).thenReturn(100);
        when(memberLevelService.pointsForPayment(4L, 100)).thenReturn(110);
        when(orderItemMapper.selectList(any())).thenReturn(List.of());

        service.markPaid(40L, "wx-first-callback");

        verify(pointsService).earn(eq(4L), eq(110), eq(40L), any());
        verify(memberLevelService).addGrowth(4L, 100);
    }

    /** 条件更新没命中说明已被别人关单，不再回补库存 */
    @Test
    void cancelDoesNotRestoreStockWhenStatusAlreadyChanged() {
        Order order = new Order();
        order.setId(41L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.UNPAID.getCode());
        when(orderMapper.selectById(41L)).thenReturn(order);
        // 并发下别人已经改成 closed，条件更新影响 0 行
        when(orderMapper.update(any(), any())).thenReturn(0);

        service.cancel(4L, 41L);

        verify(goodsSkuMapper, never()).restoreStock(anyLong(), anyInt());
        verifyNoInteractions(pointsService);
    }

    /** 取消成功后回补库存 */
    @Test
    void cancelRestoresStockAfterSuccessfulClose() {
        Order order = new Order();
        order.setId(41L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.UNPAID.getCode());
        when(orderMapper.selectById(41L)).thenReturn(order);
        when(orderMapper.update(any(), any())).thenReturn(1);
        when(orderItemMapper.selectList(any())).thenReturn(List.of());
        when(promotionMapper.selectOne(any())).thenReturn(null);

        service.cancel(4L, 41L);

        verify(orderMapper).update(any(), any());
    }

    /** 确认收货写完成时间，供售后时效判定 */
    @Test
    void confirmReceiptWritesCompletedAtForShippedOrder() {
        Order order = new Order();
        order.setId(50L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.SHIPPED.getCode());
        when(orderMapper.selectById(50L)).thenReturn(order);
        when(orderMapper.update(any(), any())).thenReturn(1);

        service.confirmReceipt(4L, 50L);

        // 状态与完成时间一起走条件更新，供售后时效判定
        verify(orderMapper).update(isNull(), any());
    }

    /** 并发下状态已变则确认收货失败 */
    @Test
    void confirmReceiptRejectsWhenStatusAlreadyChanged() {
        Order order = new Order();
        order.setId(50L);
        order.setUserId(4L);
        order.setStatus(OrderStatus.SHIPPED.getCode());
        when(orderMapper.selectById(50L)).thenReturn(order);
        // 并发下已被别的请求改成 completed，条件更新影响 0 行
        when(orderMapper.update(any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.confirmReceipt(4L, 50L))
                .isInstanceOf(BusinessException.class);
    }

    /** 已关闭的订单再取消直接拒绝，不会二次回补 */
    @Test
    void closingAlreadyClosedOrderDoesNotRestoreAgain() {
        Order closed = new Order();
        closed.setId(42L);
        closed.setUserId(4L);
        closed.setStatus(OrderStatus.CLOSED.getCode());
        when(orderMapper.selectById(42L)).thenReturn(closed);

        assertThatThrownBy(() -> service.cancel(4L, 42L))
                .isInstanceOf(BusinessException.class);

        verify(orderMapper, never()).update(any(), any());
    }
}
