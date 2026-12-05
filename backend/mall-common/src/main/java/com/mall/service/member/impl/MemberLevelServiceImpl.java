package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.dto.user.MemberLevelVO;
import com.mall.entity.user.MemberAccount;
import com.mall.mapper.user.MemberAccountMapper;
import com.mall.service.member.MemberLevelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberLevelServiceImpl implements MemberLevelService {

    /** 成长值门槛：0 / 500 / 1500 / 3000 元 */
    private static final int[] THRESHOLDS = {0, 500, 1500, 3000};
    private static final String[] NAMES = {"普通会员", "银卡会员", "金卡会员", "钻石会员"};
    /** 积分倍率分子：10 / 12 / 15 / 20，除以 10 即倍率 */
    private static final int[] RATE_NUMERATORS = {10, 12, 15, 20};

    private final MemberAccountMapper accountMapper;

    public MemberLevelVO current(Long userId) {
        MemberAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MemberAccount>()
                .eq(MemberAccount::getUserId, userId).last("limit 1"));
        return toVO(account);
    }

    public int pointsForPayment(Long userId, int basePoints) {
        int level = current(userId).getLevel();
        return basePoints * RATE_NUMERATORS[level - 1] / 10;
    }

    @Transactional
    public MemberLevelVO addGrowth(Long userId, int growth) {
        if (growth <= 0) {
            return current(userId);
        }
        accountMapper.ensureAccount(userId);
        accountMapper.addGrowth(userId, growth);
        MemberAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MemberAccount>()
                .eq(MemberAccount::getUserId, userId).last("limit 1"));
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
        int growth = account == null || account.getGrowthValue() == null ? 0 : account.getGrowthValue();
        int level = account == null || account.getLevel() == null ? 1 : account.getLevel();
        MemberLevelVO vo = new MemberLevelVO();
        vo.setLevel(level);
        vo.setLevelName(NAMES[level - 1]);
        vo.setPointsRate(RATE_NUMERATORS[level - 1] / 10.0);
        vo.setGrowthValue(growth);
        if (level < THRESHOLDS.length) {
            int start = THRESHOLDS[level - 1];
            int next = THRESHOLDS[level];
            vo.setNextLevelName(NAMES[level]);
            vo.setNextLevelGrowth(next);
            vo.setGrowthProgress(Math.max(0, Math.min(100, (growth - start) * 100 / (next - start))));
        } else {
            vo.setGrowthProgress(100);
        }
        return vo;
    }

    private int levelOf(int growth) {
        int level = 1;
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (growth >= THRESHOLDS[i]) {
                level = i + 1;
            }
        }
        return level;
    }
}
