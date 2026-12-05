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
        return toVO(account == null ? 0 : account.getGrowthValue());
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
        }
        return toVO(account == null ? 0 : account.getGrowthValue());
    }

    private MemberLevelVO toVO(int growth) {
        int level = levelOf(growth);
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
            vo.setGrowthProgress(Math.min(100, (growth - start) * 100 / (next - start)));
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
