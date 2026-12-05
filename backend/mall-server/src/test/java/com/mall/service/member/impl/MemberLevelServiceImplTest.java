package com.mall.service.member.impl;

import com.mall.dto.user.MemberLevelVO;
import com.mall.entity.user.MemberAccount;
import com.mall.mapper.user.MemberAccountMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberLevelServiceImplTest {

    @Mock
    private MemberAccountMapper accountMapper;

    @InjectMocks
    private MemberLevelServiceImpl service;

    @Test
    void noAccountIsOrdinaryLevel() {
        when(accountMapper.selectOne(any())).thenReturn(null);

        MemberLevelVO vo = service.current(4L);

        assertThat(vo.getLevel()).isEqualTo(1);
        assertThat(vo.getLevelName()).isEqualTo("普通会员");
        assertThat(vo.getNextLevelGrowth()).isEqualTo(500);
        assertThat(vo.getGrowthProgress()).isZero();
    }

    @Test
    void silverLevelEarnsOnePointTwoTimes() {
        MemberAccount account = new MemberAccount();
        account.setUserId(4L);
        account.setLevel(2);
        account.setGrowthValue(800);
        when(accountMapper.selectOne(any())).thenReturn(account);

        assertThat(service.pointsForPayment(4L, 100)).isEqualTo(120);
    }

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
}
