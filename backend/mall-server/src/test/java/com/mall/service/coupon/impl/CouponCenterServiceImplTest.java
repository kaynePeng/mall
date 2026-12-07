package com.mall.service.coupon.impl;

import com.mall.common.BusinessException;
import com.mall.entity.marketing.CouponTemplate;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.marketing.CouponTemplateMapper;
import com.mall.mapper.user.UserCouponMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 领券的并发与限领规则：重点验证走的是行锁查询，而不是先查后插的普通查询。
 */
@ExtendWith(MockitoExtension.class)
class CouponCenterServiceImplTest {

    @Mock private CouponTemplateMapper templateMapper;
    @Mock private UserCouponMapper couponMapper;

    private CouponCenterServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CouponCenterServiceImpl(templateMapper, couponMapper);
    }

    private CouponTemplate template(int perUserLimit, int totalQty) {
        CouponTemplate template = new CouponTemplate();
        template.setId(90001L);
        template.setTitle("新人无门槛券");
        template.setDiscount(500);
        template.setThreshold(0);
        template.setStatus(1);
        template.setPerUserLimit(perUserLimit);
        template.setTotalQty(totalQty);
        template.setStartTime(LocalDateTime.now().minusDays(1));
        template.setEndTime(LocalDateTime.now().plusDays(1));
        return template;
    }

    /** 领券先锁模板行再查限领，防止并发超发 */
    @Test
    void claimLocksTemplateRowBeforeCheckingLimits() {
        when(templateMapper.selectForUpdate(90001L)).thenReturn(template(1, 0));

        service.claim(4L, 90001L);

        // 必须用行锁查询，否则并发下 limit 与发行量都是先查后插
        verify(templateMapper).selectForUpdate(eq(90001L));
        verify(couponMapper).insert(any(UserCoupon.class));
    }

    /** 达到每人限领数量时拒绝 */
    @Test
    void claimRejectsWhenPerUserLimitReached() {
        when(templateMapper.selectForUpdate(90001L)).thenReturn(template(1, 0));
        when(couponMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.claim(4L, 90001L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("每人限领");

        verify(couponMapper, never()).insert(any(UserCoupon.class));
    }

    /** 券的发放总量领完时拒绝 */
    @Test
    void claimRejectsWhenQuotaExhausted() {
        when(templateMapper.selectForUpdate(90001L)).thenReturn(template(3, 10));
        // 第一次 count 是「本人已领」，第二次是「已发放总量」
        when(couponMapper.selectCount(any())).thenReturn(0L, 10L);

        assertThatThrownBy(() -> service.claim(4L, 90001L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("领完");

        verify(couponMapper, never()).insert(any(UserCoupon.class));
    }
}