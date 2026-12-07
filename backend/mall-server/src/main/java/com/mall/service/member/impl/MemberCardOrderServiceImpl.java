package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.MemberOrderStatus;
import com.mall.common.enums.PayChannel;
import com.mall.dto.member.MemberOrderVO;
import com.mall.entity.member.MemberOrder;
import com.mall.entity.member.MemberPlan;
import com.mall.entity.user.User;
import com.mall.mapper.member.MemberOrderMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.member.MemberBenefitService;
import com.mall.service.member.MemberCardOrderService;
import com.mall.service.member.MemberPlanService;
import com.mall.service.member.MemberSubscriptionService;
import com.mall.wechat.WxPayClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class MemberCardOrderServiceImpl implements MemberCardOrderService {

    private static final Logger log = LoggerFactory.getLogger(MemberCardOrderServiceImpl.class);
    /** 会员订单号前缀，支付回调靠它区分商城订单 */
    private static final String ORDER_PREFIX = "VC";
    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final MemberOrderMapper memberOrderMapper;
    private final MemberPlanService planService;
    private final MemberSubscriptionService subscriptionService;
    private final MemberBenefitService benefitService;
    private final UserMapper userMapper;
    private final WxPayClient wxPayClient;

    @Transactional
    public MemberOrderVO purchase(Long userId, Long planId, String channel, String clientIp) {
        MemberPlan plan = planService.requireEnabled(planId);
        PayChannel payChannel = PayChannel.ofCode(channel);
        if (payChannel == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的支付渠道：" + channel);
        }

        MemberOrder order = new MemberOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setPlanId(plan.getId());
        order.setPlanName(plan.getName());
        order.setDurationDays(plan.getDurationDays());
        order.setAmount(plan.getPrice());
        order.setStatus(MemberOrderStatus.UNPAID.getCode());
        order.setPayChannel(payChannel.getCode());
        memberOrderMapper.insert(order);

        MemberOrderVO vo = new MemberOrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(order.getAmount());
        vo.setStatus(order.getStatus());
        String description = "康康集市会员卡 " + plan.getName();
        if (payChannel == PayChannel.WECHAT_MP) {
            User user = userMapper.selectById(userId);
            if (user == null || user.getOpenidMp() == null) {
                throw new BusinessException(ErrorCode.USER_INVALID_CODE, "缺少小程序 openid，请重新登录");
            }
            vo.setPay(wxPayClient.jsapi(order.getOrderNo(), description, order.getAmount(), user.getOpenidMp(), clientIp));
        } else {
            vo.setPay(wxPayClient.h5(order.getOrderNo(), description, order.getAmount(), clientIp));
        }
        return vo;
    }

    public MemberOrderVO status(Long userId, String orderNo) {
        MemberOrder order = memberOrderMapper.selectOne(new LambdaQueryWrapper<MemberOrder>()
                .eq(MemberOrder::getOrderNo, orderNo).last("limit 1"));
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.MEMBER_ORDER_NOT_FOUND);
        }
        MemberOrderVO vo = new MemberOrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(order.getAmount());
        vo.setStatus(order.getStatus());
        return vo;
    }

    /**
     * 幂等：条件更新只在 unpaid 时生效；已经 paid 说明重复通知，直接返回成功让微信停止重推。
     * 开通与发券在更新成功之后做，失败也不影响「已收款」这个事实。
     */
    @Transactional
    public boolean settlePaid(String orderNo, String transactionId, Integer paidAmount) {
        MemberOrder order = memberOrderMapper.selectOne(new LambdaQueryWrapper<MemberOrder>()
                .eq(MemberOrder::getOrderNo, orderNo).last("limit 1"));
        if (order == null) {
            return false;
        }
        if (paidAmount != null && !paidAmount.equals(order.getAmount())) {
            log.error("会员卡支付金额不一致 orderNo={} order={} notify={}", orderNo, order.getAmount(), paidAmount);
            throw new BusinessException(ErrorCode.ORDER_AMOUNT_ILLEGAL);
        }
        if (MemberOrderStatus.PAID.getCode().equals(order.getStatus())) {
            return true;
        }
        int updated = memberOrderMapper.update(null, new LambdaUpdateWrapper<MemberOrder>()
                .eq(MemberOrder::getId, order.getId())
                .eq(MemberOrder::getStatus, MemberOrderStatus.UNPAID.getCode())
                .set(MemberOrder::getStatus, MemberOrderStatus.PAID.getCode())
                .set(MemberOrder::getPayTime, LocalDateTime.now())
                .set(MemberOrder::getTransactionId, transactionId));
        if (updated == 0) {
            return true;
        }
        order.setStatus(MemberOrderStatus.PAID.getCode());
        subscriptionService.activate(order.getUserId(), order);
        // 券包发放失败不影响开卡，用户可联系客服补发；当月占位记录会随异常删除
        try {
            benefitService.issueMonthlyCoupon(order.getUserId(), planService.requireEnabled(order.getPlanId()));
        } catch (RuntimeException e) {
            log.warn("开通会员后发放券包失败 userId={} orderNo={}：{}", order.getUserId(), orderNo, e.getMessage());
        }
        log.info("会员卡已开通 userId={} plan={} orderNo={}", order.getUserId(), order.getPlanName(), orderNo);
        return true;
    }

    private String generateOrderNo() {
        return ORDER_PREFIX + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}