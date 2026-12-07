package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.dto.user.MemberLevelVO;
import com.mall.entity.member.MemberLevelRule;
import com.mall.entity.user.MemberAccount;
import com.mall.mapper.member.MemberLevelRuleMapper;
import com.mall.mapper.user.MemberAccountMapper;
import com.mall.service.member.MemberLevelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberLevelServiceImpl implements MemberLevelService {

    /** 规则表为空时的兜底：与 member_level_rules 的种子一致，保证老库也能正常算等级 */
    private static final List<MemberLevelRule> DEFAULTS = List.of(
            rule(1, "普通会员", 0, 100, 100, 0, "1 倍积分"),
            rule(2, "银卡会员", 500, 120, 100, 0, "1.2 倍积分"),
            rule(3, "金卡会员", 1500, 150, 98, 1, "98 折 + 免运费 + 1.5 倍积分"),
            rule(4, "钻石会员", 3000, 200, 95, 1, "95 折 + 免运费 + 2 倍积分"));

    private final MemberAccountMapper accountMapper;
    private final MemberLevelRuleMapper ruleMapper;

    public MemberLevelVO current(Long userId) {
        return toVO(selectAccount(userId));
    }

    public int pointsForPayment(Long userId, int basePoints) {
        int level = current(userId).getLevel();
        return basePoints * pointsRate(level) / 100;
    }

    @Transactional
    public MemberLevelVO addGrowth(Long userId, int growth) {
        if (growth <= 0) {
            return current(userId);
        }
        accountMapper.ensureAccount(userId);
        accountMapper.addGrowth(userId, growth);
        MemberAccount account = selectAccount(userId);
        int newLevel = levelOf(account == null ? 0 : account.getGrowthValue());
        if (account != null && !Integer.valueOf(newLevel).equals(account.getLevel())) {
            accountMapper.updateLevel(userId, newLevel);
            account.setLevel(newLevel);
        }
        return toVO(account);
    }

    public int growthForPayment(int payAmount) {
        return payAmount / 100;
    }

    @Transactional
    public MemberLevelVO revokeGrowth(Long userId, int growth) {
        if (growth > 0) {
            accountMapper.deductGrowth(userId, growth);
        }
        return current(userId);
    }

    @Transactional
    public int settleLevels() {
        int changed = 0;
        for (MemberAccount account : accountMapper.selectList(null)) {
            int growth = account.getGrowthValue() == null ? 0 : account.getGrowthValue();
            int level = levelOf(growth);
            if (!Integer.valueOf(level).equals(account.getLevel())) {
                accountMapper.updateLevel(account.getUserId(), level);
                changed++;
            }
        }
        return changed;
    }

    /**
     * 等级取账户里存的值（升级即时写入、降级等每月结算），成长值取实时值。
     * 这样退款扣了成长值也不会当场掉级。
     */
    private MemberLevelVO toVO(MemberAccount account) {
        List<MemberLevelRule> rules = rules();
        int growth = account == null || account.getGrowthValue() == null ? 0 : account.getGrowthValue();
        int level = account == null || account.getLevel() == null ? 1 : account.getLevel();
        level = Math.max(1, Math.min(rules.size(), level));
        MemberLevelRule rule = rules.get(level - 1);

        MemberLevelVO vo = new MemberLevelVO();
        vo.setLevel(level);
        vo.setLevelName(rule.getName());
        vo.setPointsRate(rule.getPointsRate() / 100.0);
        vo.setDiscountRate(rule.getDiscountRate());
        vo.setFreeShipping(rule.getFreeShipping());
        vo.setBenefitDesc(rule.getBenefitDesc());
        vo.setGrowthValue(growth);
        if (level < rules.size()) {
            MemberLevelRule next = rules.get(level);
            int start = rule.getGrowthThreshold();
            int startGrowth = next.getGrowthThreshold() - start;
            vo.setNextLevelName(next.getName());
            vo.setNextLevelGrowth(next.getGrowthThreshold());
            vo.setGrowthProgress(startGrowth <= 0 ? 100
                    : Math.max(0, Math.min(100, (growth - start) * 100 / startGrowth)));
        } else {
            vo.setGrowthProgress(100);
        }
        return vo;
    }

    private int levelOf(int growth) {
        List<MemberLevelRule> rules = rules();
        int level = 1;
        for (MemberLevelRule rule : rules) {
            if (growth >= rule.getGrowthThreshold()) {
                level = rule.getLevel();
            }
        }
        return level;
    }

    private int pointsRate(int level) {
        return rules().get(level - 1).getPointsRate();
    }

    /** 每次现查（4 行小表），后台改完立即生效，不用重启也不用清缓存 */
    private List<MemberLevelRule> rules() {
        List<MemberLevelRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<MemberLevelRule>()
                .orderByAsc(MemberLevelRule::getLevel));
        return rules == null || rules.isEmpty() ? DEFAULTS : rules;
    }

    private MemberAccount selectAccount(Long userId) {
        return accountMapper.selectOne(new LambdaQueryWrapper<MemberAccount>()
                .eq(MemberAccount::getUserId, userId).last("limit 1"));
    }

    private static MemberLevelRule rule(int level, String name, int threshold, int pointsRate,
                                        int discountRate, int freeShipping, String benefitDesc) {
        MemberLevelRule rule = new MemberLevelRule();
        rule.setLevel(level);
        rule.setName(name);
        rule.setGrowthThreshold(threshold);
        rule.setPointsRate(pointsRate);
        rule.setDiscountRate(discountRate);
        rule.setFreeShipping(freeShipping);
        rule.setBenefitDesc(benefitDesc);
        return rule;
    }
}