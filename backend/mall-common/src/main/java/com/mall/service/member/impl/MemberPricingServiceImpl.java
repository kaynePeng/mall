package com.mall.service.member.impl;

import com.mall.dto.user.MemberLevelVO;
import com.mall.entity.member.MemberPlan;
import com.mall.service.member.MemberLevelService;
import com.mall.service.member.MemberPricingService;
import com.mall.service.member.MemberSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MemberPricingServiceImpl implements MemberPricingService {

    private final MemberLevelService memberLevelService;
    private final MemberSubscriptionService memberSubscriptionService;

    @Override
    public Quote quote(Long userId, int totalAmount, boolean seckillApplied) {
        // 秒杀价不再叠加会员折扣，避免活动价被二次打折
        int discount = 0;
        boolean freeShipping = false;
        if (!seckillApplied) {
            MemberLevelVO level = memberLevelService.current(userId);
            int rate = level == null || level.getDiscountRate() == null ? 100
                    : Math.max(1, Math.min(100, level.getDiscountRate()));
            discount = totalAmount - totalAmount * rate / 100;
            freeShipping = isFreeShipping(level);
        }
        // 付费卡与等级是双轨：免邮取或，折扣仍只认等级
        MemberPlan card = memberSubscriptionService.activePlan(userId);
        return new Quote(discount, freeShipping || isFreeShipping(card));
    }

    private boolean isFreeShipping(MemberLevelVO level) {
        return level != null && Integer.valueOf(1).equals(level.getFreeShipping());
    }

    private boolean isFreeShipping(MemberPlan plan) {
        return plan != null && Integer.valueOf(1).equals(plan.getFreeShipping());
    }
}