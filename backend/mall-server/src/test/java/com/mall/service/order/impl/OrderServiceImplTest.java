package com.mall.service.order.impl;

import com.mall.dto.order.OrderCreateReq;
import com.mall.dto.order.OrderItemReq;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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
                pointsService, memberLevelService);
        ReflectionTestUtils.setField(service, "unpaidTimeoutMinutes", 30L);
        ReflectionTestUtils.setField(service, "pointsPerFen", 1);
        ReflectionTestUtils.setField(service, "maxPointsDiscountPercent", 50);
    }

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
        when(orderItemMapper.insert(org.mockito.ArgumentMatchers.<OrderItem>any())).thenAnswer(invocation -> {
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

    @Test
    void duplicatePayCallbackDoesNotGrantPointsTwice() {
        Order order = new Order();
        order.setId(40L);
        order.setUserId(4L);
        order.setStatus("unpaid");
        order.setPayAmount(10000);
        when(orderMapper.selectById(40L)).thenReturn(order);
        // 第二次回调时条件更新影响 0 行
        when(orderMapper.update(any(), any())).thenReturn(0);

        service.markPaid(40L, "wx-second-callback");

        verifyNoInteractions(pointsService);
        verify(memberLevelService, never()).addGrowth(anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void firstPayCallbackGrantsPointsOnce() {
        Order order = new Order();
        order.setId(40L);
        order.setUserId(4L);
        order.setStatus("unpaid");
        order.setPayAmount(10000);
        when(orderMapper.selectById(40L)).thenReturn(order);
        when(orderMapper.update(any(), any())).thenReturn(1);
        when(memberLevelService.pointsForPayment(4L, 100)).thenReturn(110);
        when(orderItemMapper.selectList(any())).thenReturn(List.of());

        service.markPaid(40L, "wx-first-callback");

        verify(pointsService).earn(eq(4L), eq(110), eq(40L), any());
        verify(memberLevelService).addGrowth(4L, 100);
    }

    @Test
    void cancelDoesNotRestoreStockWhenStatusAlreadyChanged() {
        Order order = new Order();
        order.setId(41L);
        order.setUserId(4L);
        order.setStatus("unpaid");
        when(orderMapper.selectById(41L)).thenReturn(order);
        // 并发下别人已经改成 closed，条件更新影响 0 行
        when(orderMapper.update(any(), any())).thenReturn(0);

        service.cancel(4L, 41L);

        verify(goodsSkuMapper, never()).restoreStock(anyLong(), org.mockito.ArgumentMatchers.anyInt());
        verifyNoInteractions(pointsService);
    }

    @Test
    void cancelRestoresStockAfterSuccessfulClose() {
        Order order = new Order();
        order.setId(41L);
        order.setUserId(4L);
        order.setStatus("unpaid");
        when(orderMapper.selectById(41L)).thenReturn(order);
        when(orderMapper.update(any(), any())).thenReturn(1);
        when(orderItemMapper.selectList(any())).thenReturn(List.of());
        when(promotionMapper.selectOne(any())).thenReturn(null);

        service.cancel(4L, 41L);

        verify(orderMapper).update(any(), any());
    }

    @Test
    void closingAlreadyClosedOrderDoesNotRestoreAgain() {
        Order closed = new Order();
        closed.setId(42L);
        closed.setUserId(4L);
        closed.setStatus("closed");
        when(orderMapper.selectById(42L)).thenReturn(closed);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.cancel(4L, 42L))
                .isInstanceOf(com.mall.common.BusinessException.class);

        verify(orderMapper, never()).update(any(), any());
    }
}