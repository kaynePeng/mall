package com.mall.service.member;

import com.mall.common.PageResult;
import com.mall.dto.member.MemberRevenueVO;
import com.mall.dto.member.MemberSubscriptionVO;

/**
 * 后台会员订阅：只读查询，用于看谁买了卡、什么时候到期、收了多少钱。
 */
public interface AdminMemberSubscriptionService {

    PageResult<MemberSubscriptionVO> page(int page, int size, String status, String keyword);

    /** 收款口径：只统计已支付的会员卡订单，按支付时间归属月份，不做摊销 */
    MemberRevenueVO revenue();
}