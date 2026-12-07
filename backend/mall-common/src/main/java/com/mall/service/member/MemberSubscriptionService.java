package com.mall.service.member;

import com.mall.dto.member.MemberCardVO;
import com.mall.entity.member.MemberOrder;
import com.mall.entity.member.MemberPlan;

/**
 * 会员卡订阅：一个用户一张卡，续费累加到期时间；权益与等级互不顶替。
 */
public interface MemberSubscriptionService {

    MemberCardVO card(Long userId);

    /** 生效中的卡对应套餐，未开卡或已过期返回 null；下单算免邮用 */
    MemberPlan activePlan(Long userId);

    /** 支付回调置为已支付后调用：开通或续期，并立即发当月的券包 */
    void activate(Long userId, MemberOrder order);

    /** 定时任务：把到期的卡置为 expired，返回条数 */
    int expireOutdated();
}