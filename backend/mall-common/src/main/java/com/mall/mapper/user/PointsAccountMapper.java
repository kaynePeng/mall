package com.mall.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.user.PointsAccount;
import org.apache.ibatis.annotations.Param;

/**
 * 积分账户。加减积分 SQL 在 resources/mapper/user/PointsAccountMapper.xml。
 */
public interface PointsAccountMapper extends BaseMapper<PointsAccount> {

    /** 首次赠送积分前确保账户存在 */
    int ensureAccount(@Param("userId") Long userId);

    /** 抵扣积分：余额不足返回 0，由调用方回滚订单 */
    int deduct(@Param("userId") Long userId, @Param("points") int points);

    int add(@Param("userId") Long userId, @Param("points") int points);
}