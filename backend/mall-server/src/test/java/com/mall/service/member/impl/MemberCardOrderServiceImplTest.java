package com.mall.service.member.impl;

import com.mall.common.BusinessException;
import com.mall.dto.member.MemberOrderVO;
import com.mall.entity.member.MemberOrder;
import com.mall.entity.member.MemberPlan;
import com.mall.entity.user.User;
import com.mall.mapper.member.MemberOrderMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.member.MemberBenefitService;
import com.mall.service.member.MemberPlanService;
import com.mall.service.member.MemberSubscriptionService;
import com.mall.wechat.WxPayClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员卡支付回调：只在 unpaid → paid 成功那一次开通，重复通知不再续期。
 */
@ExtendWith(MockitoExtension.class)
class MemberCardOrderServiceImplTest {

    @Mock private MemberOrderMapper memberOrderMapper;
    @Mock private MemberPlanService planService;
    @Mock private MemberSubscriptionService subscriptionService;
    @Mock private MemberBenefitService benefitService;
    @Mock private UserMapper userMapper;
    @Mock private WxPayClient wxPayClient;

    private MemberCardOrderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemberCardOrderServiceImpl(memberOrderMapper, planService, subscriptionService,
                benefitService, userMapper, wxPayClient);
    }

    /** 支付回调激活会员卡，并发一次月度券 */
    @Test
    void paidCallbackActivatesCardAndIssuesCouponsOnce() {
        when(memberOrderMapper.selectOne(any())).thenReturn(unpaid());
        when(memberOrderMapper.update(any(), any())).thenReturn(1);
        when(planService.requireEnabled(1L)).thenReturn(plan());

        boolean handled = service.settlePaid("VC20261207120000001", "wx-tx", 990);

        assertThat(handled).isTrue();
        verify(subscriptionService).activate(eq(4L), any(MemberOrder.class));
        verify(benefitService).issueMonthlyCoupon(eq(4L), any(MemberPlan.class));
    }

    /** 重复回调不会把有效期加两次 */
    @Test
    void duplicateCallbackDoesNotExtendTwice() {
        MemberOrder paid = unpaid();
        paid.setStatus("paid");
        when(memberOrderMapper.selectOne(any())).thenReturn(paid);

        assertThat(service.settlePaid("VC20261207120000001", "wx-tx", 990)).isTrue();

        verify(subscriptionService, never()).activate(any(), any());
        verify(benefitService, never()).issueMonthlyCoupon(any(), any());
    }

    /** 并发下条件更新没命中就跳过激活，避免重复开通 */
    @Test
    void concurrentCallbackWithNoRowUpdatedSkipsActivation() {
        when(memberOrderMapper.selectOne(any())).thenReturn(unpaid());
        // 另一个线程已经置为 paid，条件更新影响 0 行
        when(memberOrderMapper.update(any(), any())).thenReturn(0);

        assertThat(service.settlePaid("VC20261207120000001", "wx-tx", 990)).isTrue();

        verify(subscriptionService, never()).activate(any(), any());
    }

    /** 回调金额与订单应付不一致时拒绝 */
    @Test
    void amountMismatchIsRejected() {
        when(memberOrderMapper.selectOne(any())).thenReturn(unpaid());

        assertThatThrownBy(() -> service.settlePaid("VC20261207120000001", "wx-tx", 1))
                .isInstanceOf(BusinessException.class);
        verify(memberOrderMapper, never()).update(any(), any());
    }

    /** 购买返回前端调起支付所需的参数 */
    @Test
    void purchaseReturnsPayParamsFromGateway() {
        MemberPlan plan = plan();
        when(planService.requireEnabled(1L)).thenReturn(plan);
        User user = new User();
        user.setOpenidMp("openid-mp");
        when(userMapper.selectById(4L)).thenReturn(user);
        com.mall.dto.order.PayVO pay = new com.mall.dto.order.PayVO();
        pay.setPaySign("sign");
        when(wxPayClient.jsapi(any(), any(), eq(990), eq("openid-mp"), any())).thenReturn(pay);

        MemberOrderVO vo = service.purchase(4L, 1L, "mp-weixin", "127.0.0.1");

        assertThat(vo.getOrderNo()).startsWith("VC");
        assertThat(vo.getAmount()).isEqualTo(990);
        assertThat(vo.getPay().getPaySign()).isEqualTo("sign");
        verify(memberOrderMapper).insert(any(MemberOrder.class));
    }

    private MemberOrder unpaid() {
        MemberOrder order = new MemberOrder();
        order.setId(11L);
        order.setOrderNo("VC20261207120000001");
        order.setUserId(4L);
        order.setPlanId(1L);
        order.setPlanName("月卡");
        order.setDurationDays(30);
        order.setAmount(990);
        order.setStatus("unpaid");
        return order;
    }

    private MemberPlan plan() {
        MemberPlan plan = new MemberPlan();
        plan.setId(1L);
        plan.setName("月卡");
        plan.setDurationDays(30);
        plan.setPrice(990);
        plan.setStatus(1);
        plan.setMonthlyCouponCount(2);
        plan.setMonthlyCouponAmount(500);
        return plan;
    }
}