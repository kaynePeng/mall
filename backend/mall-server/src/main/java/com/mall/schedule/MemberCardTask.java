package com.mall.schedule;

import com.mall.service.member.MemberBenefitService;
import com.mall.service.member.MemberSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 付费会员的三件日常：过期降级、每月券包、生日礼。
 * 都靠唯一键或条件更新保证幂等，多实例用 Redis 锁互斥，没抢到锁就等下一轮。
 */
@Component
@RequiredArgsConstructor
public class MemberCardTask {

    private static final Logger log = LoggerFactory.getLogger(MemberCardTask.class);

    private final MemberSubscriptionService subscriptionService;
    private final MemberBenefitService benefitService;
    private final ScheduleLock scheduleLock;

    @Scheduled(cron = "0 5 0 * * ?")
    public void expireCards() {
        scheduleLock.runLocked("member-card-expire", Duration.ofMinutes(10), () -> {
            int count = subscriptionService.expireOutdated();
            if (count > 0) {
                log.info("会员卡过期 {} 张", count);
            }
        });
    }

    @Scheduled(cron = "0 10 0 1 * ?")
    public void issueMonthlyCoupons() {
        scheduleLock.runLocked("member-card-monthly", Duration.ofMinutes(60), () -> {
            int count = benefitService.issueMonthlyForAll();
            log.info("会员券包发放完成，覆盖 {} 张生效卡", count);
        });
    }

    @Scheduled(cron = "0 20 0 * * ?")
    public void issueBirthdayCoupons() {
        scheduleLock.runLocked("member-card-birthday", Duration.ofMinutes(30), () -> {
            int count = benefitService.issueBirthdayCoupons();
            if (count > 0) {
                log.info("会员生日礼发放 {} 张", count);
            }
        });
    }
}