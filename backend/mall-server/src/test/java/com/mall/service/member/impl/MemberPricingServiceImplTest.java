package com.mall.service.member.impl;

import com.mall.dto.user.MemberLevelVO;
import com.mall.entity.member.MemberPlan;
import com.mall.service.member.MemberLevelService;
import com.mall.service.member.MemberPricingService;
import com.mall.service.member.MemberSubscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberPricingServiceImplTest {

    @Mock private MemberLevelService memberLevelService;
    @Mock private MemberSubscriptionService memberSubscriptionService;

    private MemberPricingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemberPricingServiceImpl(memberLevelService, memberSubscriptionService);
    }

    private MemberLevelVO level(int discountRate, int freeShipping) {
        MemberLevelVO vo = new MemberLevelVO();
        vo.setDiscountRate(discountRate);
        vo.setFreeShipping(freeShipping);
        return vo;
    }

    private MemberPlan card(int freeShipping) {
        MemberPlan plan = new MemberPlan();
        plan.setFreeShipping(freeShipping);
        return plan;
    }

    @Test
    void levelDiscountAndFreeShippingApplied() {
        when(memberLevelService.current(4L)).thenReturn(level(98, 1));
        when(memberSubscriptionService.activePlan(4L)).thenReturn(null);

        MemberPricingService.Quote quote = service.quote(4L, 10000, false);

        assertThat(quote.discount()).isEqualTo(200);
        assertThat(quote.freeShipping()).isTrue();
    }

    @Test
    void seckillSkipsDiscountButCardStillGrantsFreeShipping() {
        when(memberSubscriptionService.activePlan(4L)).thenReturn(card(1));

        MemberPricingService.Quote quote = service.quote(4L, 10000, true);

        // 秒杀价不再叠加折扣，等级也不参与；免邮只看卡
        assertThat(quote.discount()).isZero();
        assertThat(quote.freeShipping()).isTrue();
        verify(memberLevelService, never()).current(anyLong());
    }

    @Test
    void paidCardGrantsFreeShippingWithoutDiscount() {
        when(memberLevelService.current(4L)).thenReturn(level(100, 0));
        when(memberSubscriptionService.activePlan(4L)).thenReturn(card(1));

        MemberPricingService.Quote quote = service.quote(4L, 5000, false);

        assertThat(quote.discount()).isZero();
        assertThat(quote.freeShipping()).isTrue();
    }

    @Test
    void noLevelAndNoCardIsFullPriceWithFreight() {
        when(memberLevelService.current(4L)).thenReturn(null);
        when(memberSubscriptionService.activePlan(4L)).thenReturn(null);

        MemberPricingService.Quote quote = service.quote(4L, 10000, false);

        assertThat(quote.discount()).isZero();
        assertThat(quote.freeShipping()).isFalse();
    }

    @Test
    void outOfRangeDiscountRateIsClamped() {
        // 后台改库把折扣写成 0 或负数时按 1% 计价兜底（不会算成负数），超过 100 视为原价
        when(memberLevelService.current(4L)).thenReturn(level(0, 0));
        when(memberSubscriptionService.activePlan(any())).thenReturn(null);

        assertThat(service.quote(4L, 10000, false).discount()).isEqualTo(9900);

        when(memberLevelService.current(4L)).thenReturn(level(150, 0));
        assertThat(service.quote(4L, 10000, false).discount()).isZero();
    }
}