package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.enums.CouponStatus;
import com.mall.common.enums.MemberBenefitType;
import com.mall.common.enums.SubscriptionStatus;
import com.mall.entity.member.MemberBenefitLog;
import com.mall.entity.member.MemberPlan;
import com.mall.entity.member.MemberSubscription;
import com.mall.entity.user.User;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.member.MemberBenefitLogMapper;
import com.mall.mapper.member.MemberPlanMapper;
import com.mall.mapper.member.MemberSubscriptionMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.member.MemberBenefitService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 权益发放：先写 member_benefit_logs 占位（唯一键），再去发券，保证任务重跑与并发回调都不会多发。
 * 这里不加事务：单条 insert 自动提交，占位冲突能直接跳过，不会把上层的支付落库拖进回滚。
 */
@Service
@RequiredArgsConstructor
public class MemberBenefitServiceImpl implements MemberBenefitService {

    private static final Logger log = LoggerFactory.getLogger(MemberBenefitServiceImpl.class);

    private final MemberBenefitLogMapper benefitLogMapper;
    private final MemberSubscriptionMapper subscriptionMapper;
    private final MemberPlanMapper planMapper;
    private final UserCouponMapper couponMapper;
    private final UserMapper userMapper;

    public void issueMonthlyCoupon(Long userId, MemberPlan plan) {
        if (plan == null) {
            return;
        }
        int count = plan.getMonthlyCouponCount() == null ? 0 : plan.getMonthlyCouponCount();
        int amount = plan.getMonthlyCouponAmount() == null ? 0 : plan.getMonthlyCouponAmount();
        if (count <= 0 || amount <= 0) {
            return;
        }
        YearMonth month = YearMonth.now();
        String period = month.toString();
        MemberBenefitLog claim = claim(userId, MemberBenefitType.MONTHLY_COUPON, period);
        if (claim == null) {
            return;
        }
        try {
            LocalDateTime start = LocalDateTime.now();
            LocalDateTime end = month.atEndOfMonth().atTime(23, 59, 59);
            String title = "会员券包 " + period + " · " + amount / 100 + " 元无门槛";
            Long couponId = null;
            for (int i = 0; i < count; i++) {
                couponId = insertCoupon(userId, title, amount, start, end);
            }
            claim.setCouponId(couponId);
            benefitLogMapper.updateById(claim);
        } catch (RuntimeException e) {
            // 券没发成功就把占位删掉，下个月任务或重试还能补发
            benefitLogMapper.deleteById(claim.getId());
            throw e;
        }
    }

    public int issueMonthlyForAll() {
        List<MemberSubscription> subs = activeSubscriptions();
        if (subs.isEmpty()) {
            return 0;
        }
        Map<Long, MemberPlan> plans = plansOf(subs);
        int issued = 0;
        for (MemberSubscription sub : subs) {
            try {
                issueMonthlyCoupon(sub.getUserId(), plans.get(sub.getPlanId()));
                issued++;
            } catch (RuntimeException e) {
                log.warn("发放会员券包失败 userId={}：{}", sub.getUserId(), e.getMessage());
            }
        }
        return issued;
    }

    public int issueBirthdayCoupons() {
        LocalDate today = LocalDate.now();
        List<User> birthdayUsers = userMapper.selectList(new LambdaQueryWrapper<User>()
                .isNotNull(User::getBirthday)
                .apply("MONTH(birthday) = {0} AND DAY(birthday) = {1}", today.getMonthValue(), today.getDayOfMonth()));
        if (birthdayUsers.isEmpty()) {
            return 0;
        }
        Map<Long, MemberSubscription> activeByUser = activeSubscriptions().stream()
                .collect(Collectors.toMap(MemberSubscription::getUserId, Function.identity(), (a, b) -> a));
        Map<Long, MemberPlan> plans = plansOf(activeByUser.values());
        int issued = 0;
        for (User user : birthdayUsers) {
            MemberSubscription sub = activeByUser.get(user.getId());
            MemberPlan plan = sub == null ? null : plans.get(sub.getPlanId());
            int amount = plan == null || plan.getBirthdayCouponAmount() == null ? 0 : plan.getBirthdayCouponAmount();
            if (amount <= 0) {
                continue;
            }
            try {
                if (issueBirthdayCoupon(user.getId(), amount, today.getYear())) {
                    issued++;
                }
            } catch (RuntimeException e) {
                log.warn("发放生日礼失败 userId={}：{}", user.getId(), e.getMessage());
            }
        }
        return issued;
    }

    private boolean issueBirthdayCoupon(Long userId, int amount, int year) {
        MemberBenefitLog claim = claim(userId, MemberBenefitType.BIRTHDAY_COUPON, String.valueOf(year));
        if (claim == null) {
            return false;
        }
        try {
            LocalDateTime start = LocalDateTime.now();
            LocalDateTime end = start.plusDays(30);
            Long couponId = insertCoupon(userId, "生日礼券 · " + amount / 100 + " 元无门槛", amount, start, end);
            claim.setCouponId(couponId);
            benefitLogMapper.updateById(claim);
            return true;
        } catch (RuntimeException e) {
            benefitLogMapper.deleteById(claim.getId());
            throw e;
        }
    }

    /** 占位成功返回记录；已被别的请求/任务占用返回 null */
    private MemberBenefitLog claim(Long userId, MemberBenefitType type, String period) {
        MemberBenefitLog entry = new MemberBenefitLog();
        entry.setUserId(userId);
        entry.setType(type.getCode());
        entry.setPeriod(period);
        try {
            benefitLogMapper.insert(entry);
            return entry;
        } catch (DuplicateKeyException e) {
            return null;
        }
    }

    private Long insertCoupon(Long userId, String title, int amount, LocalDateTime start, LocalDateTime end) {
        UserCoupon coupon = new UserCoupon();
        coupon.setUserId(userId);
        coupon.setTitle(title);
        coupon.setDiscount(amount);
        coupon.setThreshold(0);
        coupon.setStartTime(start);
        coupon.setEndTime(end);
        coupon.setStatus(CouponStatus.VALID.getCode());
        couponMapper.insert(coupon);
        return coupon.getId();
    }

    /** 生效中的卡按到期时间过滤，任务没跑到也不会给过期卡发券 */
    private List<MemberSubscription> activeSubscriptions() {
        return subscriptionMapper.selectList(new LambdaQueryWrapper<MemberSubscription>()
                .eq(MemberSubscription::getStatus, SubscriptionStatus.ACTIVE.getCode())
                .gt(MemberSubscription::getEndTime, LocalDateTime.now()));
    }

    private Map<Long, MemberPlan> plansOf(Collection<MemberSubscription> subs) {
        List<Long> planIds = subs.stream().map(MemberSubscription::getPlanId).distinct().toList();
        if (planIds.isEmpty()) {
            return Map.of();
        }
        return planMapper.selectBatchIds(planIds).stream()
                .collect(Collectors.toMap(MemberPlan::getId, Function.identity(), (a, b) -> a));
    }
}