package com.mall.service.member;

import com.mall.dto.member.MemberOrderVO;

/**
 * 会员卡购买：下单只生成预支付参数，开通/续期一律以微信回调为准。
 */
public interface MemberCardOrderService {

    /** 购买或续费：创建会员订单并发起预支付，返回订单号与支付参数 */
    MemberOrderVO purchase(Long userId, Long planId, String channel, String clientIp);

    /** 轮询支付结果：支付回调有延迟，前端按状态判断是否开通成功 */
    MemberOrderVO status(Long userId, String orderNo);

    /** 支付回调：按单号幂等置为已支付并开通/续期，返回是否为本服务处理的单 */
    boolean settlePaid(String orderNo, String transactionId, Integer paidAmount);
}