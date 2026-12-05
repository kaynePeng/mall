package com.mall.schedule;

import com.mall.service.member.MemberLevelService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 会员等级月度结算：退款只扣成长值不降级，等级等到每月 1 日凌晨统一按成长值重算，
 * 避免单笔退款当天就把用户的长期身份打下来。
 * shortcut: 单实例定时任务，多实例重复结算幂等（只改不一致的行），集群化后改分布式调度。
 */
@Component
@RequiredArgsConstructor
public class MemberLevelSettleTask {

    private static final Logger log = LoggerFactory.getLogger(MemberLevelSettleTask.class);

    private final MemberLevelService memberLevelService;

    @Scheduled(cron = "0 0 3 1 * ?")
    public void settleLevels() {
        int count = memberLevelService.settleLevels();
        if (count > 0) {
            log.info("会员等级结算，调整 {} 个账户", count);
        }
    }
}