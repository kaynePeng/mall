package com.mall.service.member.impl;

import com.mall.dto.user.MemberLevelVO;
import com.mall.entity.member.MemberLevelRule;
import com.mall.entity.user.MemberAccount;
import com.mall.mapper.member.MemberLevelRuleMapper;
import com.mall.mapper.user.MemberAccountMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberLevelServiceImplTest {

    @Mock
    private MemberAccountMapper accountMapper;
    @Mock
    private MemberLevelRuleMapper ruleMapper;

    @InjectMocks
    private MemberLevelServiceImpl service;

    /** 没有会员账户的用户按普通会员对待 */
    @Test
    void noAccountIsOrdinaryLevel() {
        when(accountMapper.selectOne(any())).thenReturn(null);

        MemberLevelVO vo = service.current(4L);

        assertThat(vo.getLevel()).isEqualTo(1);
        assertThat(vo.getLevelName()).isEqualTo("普通会员");
        assertThat(vo.getNextLevelGrowth()).isEqualTo(500);
        assertThat(vo.getGrowthProgress()).isZero();
    }

    /** 银卡积分按 1.2 倍发放 */
    @Test
    void silverLevelEarnsOnePointTwoTimes() {
        MemberAccount account = new MemberAccount();
        account.setUserId(4L);
        account.setLevel(2);
        account.setGrowthValue(800);
        when(accountMapper.selectOne(any())).thenReturn(account);

        assertThat(service.pointsForPayment(4L, 100)).isEqualTo(120);
    }

    /** 成长值够就升级，进度封顶在下一级门槛 */
    @Test
    void growthUpgradesLevelAndCapsProgress() {
        MemberAccount after = new MemberAccount();
        after.setUserId(4L);
        after.setLevel(2);
        after.setGrowthValue(1600);
        when(accountMapper.selectOne(any())).thenReturn(after);

        MemberLevelVO vo = service.addGrowth(4L, 800);

        assertThat(vo.getLevel()).isEqualTo(3);
        assertThat(vo.getLevelName()).isEqualTo("金卡会员");
        assertThat(vo.getGrowthProgress()).isEqualTo(6);
    }

    /** 最高等级没有下一级，进度显示满格 */
    @Test
    void diamondLevelHasNoNextLevel() {
        MemberAccount account = new MemberAccount();
        account.setUserId(4L);
        account.setLevel(4);
        account.setGrowthValue(3200);
        when(accountMapper.selectOne(any())).thenReturn(account);

        MemberLevelVO vo = service.current(4L);

        assertThat(vo.getLevelName()).isEqualTo("钻石会员");
        assertThat(vo.getNextLevelName()).isNull();
        assertThat(vo.getGrowthProgress()).isEqualTo(100);
        assertThat(vo.getPointsRate()).isEqualTo(2.0);
    }

    /** 退款扣成长值时等级不当场下调，等每月结算 */
    @Test
    void revokeGrowthKeepsLevelUntilSettlement() {
        MemberAccount account = new MemberAccount();
        account.setUserId(4L);
        account.setLevel(2);
        account.setGrowthValue(424);
        when(accountMapper.selectOne(any())).thenReturn(account);

        MemberLevelVO vo = service.revokeGrowth(4L, 96);

        assertThat(vo.getLevel()).isEqualTo(2);
        verify(accountMapper, never()).updateLevel(anyLong(), anyInt());
    }

    /** 每月结算只修等级与成长值不匹配的账户 */
    @Test
    void settleLevelsOnlyFixesMismatchedAccounts() {
        MemberAccount demoted = new MemberAccount();
        demoted.setUserId(4L);
        demoted.setLevel(2);
        demoted.setGrowthValue(424);
        MemberAccount matched = new MemberAccount();
        matched.setUserId(5L);
        matched.setLevel(3);
        matched.setGrowthValue(1600);
        when(accountMapper.selectList(isNull())).thenReturn(List.of(demoted, matched));

        assertThat(service.settleLevels()).isEqualTo(1);
        verify(accountMapper).updateLevel(4L, 1);
        verify(accountMapper, never()).updateLevel(5L, 3);
    }

    /** 支付 1 元记 1 点成长值 */
    @Test
    void growthForPaymentIsOnePerYuan() {
        assertThat(service.growthForPayment(9600)).isEqualTo(96);
        assertThat(service.growthForPayment(50)).isZero();
    }

    /** 等级门槛与权益由数据库配置驱动，不写死在代码里 */
    @Test
    void rulesFromDatabaseDriveThresholdsAndBenefits() {
        MemberAccount account = new MemberAccount();
        account.setUserId(4L);
        account.setLevel(2);
        account.setGrowthValue(700);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(ruleMapper.selectList(any())).thenReturn(List.of(
                rule(1, "普通会员", 0, 100, 100, 0),
                rule(2, "银卡会员", 600, 130, 96, 1),
                rule(3, "金卡会员", 2000, 160, 92, 1),
                rule(4, "钻石会员", 4000, 220, 88, 1)));

        MemberLevelVO vo = service.current(4L);

        // 门槛改成 600/2000/4000 后，下一级是 2000，进度按新区间算
        assertThat(vo.getLevelName()).isEqualTo("银卡会员");
        assertThat(vo.getNextLevelGrowth()).isEqualTo(2000);
        assertThat(vo.getGrowthProgress()).isEqualTo(7);
        assertThat(vo.getPointsRate()).isEqualTo(1.3);
        assertThat(vo.getDiscountRate()).isEqualTo(96);
        assertThat(vo.getFreeShipping()).isEqualTo(1);
        assertThat(service.pointsForPayment(4L, 100)).isEqualTo(130);
    }

    private static MemberLevelRule rule(int level, String name, int threshold,
                                        int pointsRate, int discountRate, int freeShipping) {
        MemberLevelRule rule = new MemberLevelRule();
        rule.setLevel(level);
        rule.setName(name);
        rule.setGrowthThreshold(threshold);
        rule.setPointsRate(pointsRate);
        rule.setDiscountRate(discountRate);
        rule.setFreeShipping(freeShipping);
        return rule;
    }
}
