package com.mall.service.member.impl;

import com.mall.common.enums.CouponStatus;
import com.mall.dto.member.MemberPlanVO;
import com.mall.entity.member.MemberBenefitLog;
import com.mall.entity.member.MemberPlan;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.member.MemberBenefitLogMapper;
import com.mall.mapper.member.MemberPlanMapper;
import com.mall.mapper.member.MemberSubscriptionMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.mapper.user.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权益发放：按月按量发券，占位冲突（已发过）时一张都不发。
 */
@ExtendWith(MockitoExtension.class)
class MemberBenefitServiceImplTest {

    @Mock private MemberBenefitLogMapper benefitLogMapper;
    @Mock private MemberSubscriptionMapper subscriptionMapper;
    @Mock private MemberPlanMapper planMapper;
    @Mock private UserCouponMapper couponMapper;
    @Mock private UserMapper userMapper;

    private MemberBenefitServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemberBenefitServiceImpl(benefitLogMapper, subscriptionMapper, planMapper,
                couponMapper, userMapper);
    }

    /** 按套餐配置发月度券，张数、面额、门槛都对 */
    @Test
    void issuesConfiguredNumberOfMonthlyCoupons() {
        when(couponMapper.insert(any(UserCoupon.class))).thenAnswer(invocation -> {
            ((UserCoupon) invocation.getArgument(0)).setId(900L);
            return 1;
        });

        service.issueMonthlyCoupon(4L, plan(2, 500));

        ArgumentCaptor<UserCoupon> captor = ArgumentCaptor.forClass(UserCoupon.class);
        verify(couponMapper, times(2)).insert(captor.capture());
        List<UserCoupon> coupons = captor.getAllValues();
        assertThat(coupons.get(0).getDiscount()).isEqualTo(500);
        assertThat(coupons.get(0).getThreshold()).isZero();
        assertThat(coupons.get(0).getStatus()).isEqualTo(CouponStatus.VALID.getCode());
        // 占位记录写回最后一张券 id
        ArgumentCaptor<MemberBenefitLog> logCaptor = ArgumentCaptor.forClass(MemberBenefitLog.class);
        verify(benefitLogMapper).updateById(logCaptor.capture());
        assertThat(logCaptor.getValue().getCouponId()).isEqualTo(900L);
    }

    /** 当月已领过就不再发 */
    @Test
    void skipsWhenMonthAlreadyClaimed() {
        when(benefitLogMapper.insert(any(MemberBenefitLog.class)))
                .thenThrow(new DuplicateKeyException("uk_user_type_period"));

        service.issueMonthlyCoupon(4L, plan(2, 500));

        verify(couponMapper, never()).insert(any(UserCoupon.class));
    }

    /** 套餐没配券权益就不发 */
    @Test
    void skipsWhenPlanHasNoCouponBenefit() {
        service.issueMonthlyCoupon(4L, plan(0, 0));

        verify(benefitLogMapper, never()).insert(any(MemberBenefitLog.class));
        verify(couponMapper, never()).insert(any(UserCoupon.class));
    }

    private MemberPlan plan(int count, int amount) {
        MemberPlan plan = new MemberPlan();
        plan.setId(1L);
        plan.setName("月卡");
        plan.setMonthlyCouponCount(count);
        plan.setMonthlyCouponAmount(amount);
        plan.setBirthdayCouponAmount(1000);
        return plan;
    }
}