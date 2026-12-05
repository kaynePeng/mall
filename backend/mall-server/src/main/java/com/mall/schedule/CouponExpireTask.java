package com.mall.schedule;

import com.mall.service.coupon.CouponExpireService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 优惠券过期落库：启动两分钟后跑一次，之后每小时一次。
 * 展示侧仍按 end_time 兜底判断，这里只保证库里的状态与真实可用性一致。
 */
@Component
@RequiredArgsConstructor
public class CouponExpireTask {

    private static final Logger log = LoggerFactory.getLogger(CouponExpireTask.class);
    private static final Duration LOCK_TTL = Duration.ofMinutes(10);

    private final CouponExpireService couponExpireService;
    private final ScheduleLock scheduleLock;

    @Scheduled(fixedDelay = 3_600_000, initialDelay = 120_000)
    public void expireOverdueCoupons() {
        scheduleLock.runLocked("coupon-expire", LOCK_TTL, () -> {
            int count = couponExpireService.expireOverdue();
            if (count > 0) {
                log.info("过期优惠券落库 {} 张", count);
            }
        });
    }
}