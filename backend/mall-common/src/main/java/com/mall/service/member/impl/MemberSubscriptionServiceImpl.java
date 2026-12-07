package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mall.common.enums.SubscriptionStatus;
import com.mall.dto.member.MemberCardVO;
import com.mall.entity.member.MemberOrder;
import com.mall.entity.member.MemberPlan;
import com.mall.entity.member.MemberSubscription;
import com.mall.entity.user.User;
import com.mall.mapper.member.MemberPlanMapper;
import com.mall.mapper.member.MemberSubscriptionMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.member.MemberSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MemberSubscriptionServiceImpl implements MemberSubscriptionService {

    private final MemberSubscriptionMapper subscriptionMapper;
    private final MemberPlanMapper planMapper;
    private final UserMapper userMapper;

    public MemberCardVO card(Long userId) {
        MemberSubscription sub = selectByUser(userId);
        User user = userMapper.selectById(userId);
        MemberCardVO vo = new MemberCardVO();
        vo.setActive(0);
        vo.setRemainDays(0);
        vo.setBirthday(user == null ? null : user.getBirthday());
        LocalDateTime now = LocalDateTime.now();
        if (sub != null && sub.getEndTime() != null && sub.getEndTime().isAfter(now)) {
            vo.setActive(1);
            vo.setPlanId(sub.getPlanId());
            vo.setPlanName(sub.getPlanName());
            vo.setStartTime(sub.getStartTime());
            vo.setEndTime(sub.getEndTime());
            // 到期当天仍算可用，向上取整到自然日
            vo.setRemainDays((int) Math.max(1, Duration.between(now, sub.getEndTime()).toDays() + 1));
        }
        return vo;
    }

    public MemberPlan activePlan(Long userId) {
        MemberSubscription sub = selectByUser(userId);
        if (sub == null || sub.getEndTime() == null || !sub.getEndTime().isAfter(LocalDateTime.now())) {
            return null;
        }
        // 套餐下架后已售出的卡照旧享受权益，只在购买入口拦住
        return planMapper.selectById(sub.getPlanId());
    }

    @Transactional
    public void activate(Long userId, MemberOrder order) {
        LocalDateTime now = LocalDateTime.now();
        MemberSubscription sub = selectByUser(userId);
        if (sub == null) {
            sub = new MemberSubscription();
            sub.setUserId(userId);
            sub.setPlanId(order.getPlanId());
            sub.setPlanName(order.getPlanName());
            sub.setStartTime(now);
            sub.setEndTime(now.plusDays(order.getDurationDays()));
            sub.setStatus(SubscriptionStatus.ACTIVE.getCode());
            subscriptionMapper.insert(sub);
            return;
        }
        // 续费从原到期时间往后加，过期后再买则从现在算起
        LocalDateTime base = sub.getEndTime() != null && sub.getEndTime().isAfter(now) ? sub.getEndTime() : now;
        sub.setPlanId(order.getPlanId());
        sub.setPlanName(order.getPlanName());
        if (sub.getEndTime() == null || !sub.getEndTime().isAfter(now)) {
            sub.setStartTime(now);
        }
        sub.setEndTime(base.plusDays(order.getDurationDays()));
        sub.setStatus(SubscriptionStatus.ACTIVE.getCode());
        subscriptionMapper.updateById(sub);
    }

    public int expireOutdated() {
        return subscriptionMapper.update(null, new LambdaUpdateWrapper<MemberSubscription>()
                .eq(MemberSubscription::getStatus, SubscriptionStatus.ACTIVE.getCode())
                .le(MemberSubscription::getEndTime, LocalDateTime.now())
                .set(MemberSubscription::getStatus, SubscriptionStatus.EXPIRED.getCode()));
    }

    private MemberSubscription selectByUser(Long userId) {
        return subscriptionMapper.selectOne(new LambdaQueryWrapper<MemberSubscription>()
                .eq(MemberSubscription::getUserId, userId).last("limit 1"));
    }
}