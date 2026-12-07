package com.mall.service.member.impl;

import com.mall.entity.member.MemberSubscription;
import com.mall.mapper.member.MemberPlanMapper;
import com.mall.mapper.member.MemberSubscriptionMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.entity.member.MemberOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员卡续期：生效中的卡从原到期时间往后加，过期的卡从当天重新算。
 */
@ExtendWith(MockitoExtension.class)
class MemberSubscriptionServiceImplTest {

    @Mock private MemberSubscriptionMapper subscriptionMapper;
    @Mock private MemberPlanMapper planMapper;
    @Mock private UserMapper userMapper;

    private MemberSubscriptionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemberSubscriptionServiceImpl(subscriptionMapper, planMapper, userMapper);
    }

    /** 续费从当前到期日往后延，不重新起算 */
    @Test
    void renewalExtendsFromCurrentExpiry() {
        MemberSubscription existing = new MemberSubscription();
        existing.setId(7L);
        existing.setUserId(4L);
        existing.setPlanId(1L);
        existing.setStartTime(LocalDateTime.now().minusDays(10));
        existing.setEndTime(LocalDateTime.now().plusDays(20));
        existing.setStatus("active");
        when(subscriptionMapper.selectOne(any())).thenReturn(existing);
        // activate 会原地改这个实体，先把期望值取出来
        LocalDateTime oldEnd = existing.getEndTime();

        service.activate(4L, order(365));

        ArgumentCaptor<MemberSubscription> captor = ArgumentCaptor.forClass(MemberSubscription.class);
        verify(subscriptionMapper).updateById(captor.capture());
        MemberSubscription saved = captor.getValue();
        // 20 天剩余 + 365 天，不能从现在重新算否则用户亏掉剩余天数
        assertThat(saved.getEndTime()).isEqualTo(oldEnd.plusDays(365));
        assertThat(saved.getStatus()).isEqualTo("active");
    }

    /** 已过期的卡从当天重新起算 */
    @Test
    void expiredCardRestartsFromNow() {
        MemberSubscription expired = new MemberSubscription();
        expired.setId(8L);
        expired.setUserId(4L);
        expired.setStartTime(LocalDateTime.now().minusDays(60));
        expired.setEndTime(LocalDateTime.now().minusDays(30));
        expired.setStatus("expired");
        when(subscriptionMapper.selectOne(any())).thenReturn(expired);

        service.activate(4L, order(30));

        ArgumentCaptor<MemberSubscription> captor = ArgumentCaptor.forClass(MemberSubscription.class);
        verify(subscriptionMapper).updateById(captor.capture());
        MemberSubscription saved = captor.getValue();
        assertThat(ChronoUnit.DAYS.between(LocalDateTime.now(), saved.getEndTime())).isBetween(29L, 30L);
        assertThat(saved.getStartTime()).isAfter(LocalDateTime.now().minusMinutes(1));
    }

    private MemberOrder order(int durationDays) {
        MemberOrder order = new MemberOrder();
        order.setPlanId(3L);
        order.setPlanName("年卡");
        order.setDurationDays(durationDays);
        order.setAmount(8800);
        return order;
    }
}