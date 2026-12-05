package com.mall.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.PointsAccount;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface PointsAccountMapper extends BaseMapper<PointsAccount> {

    /** 首次赠送积分前确保账户存在 */
    @Insert("INSERT IGNORE INTO points_accounts (user_id, points, create_time, update_time, deleted) "
            + "VALUES (#{userId}, 0, NOW(), NOW(), 0)")
    int ensureAccount(@Param("userId") Long userId);

    /** 抵扣积分：余额不足返回 0，由调用方回滚订单 */
    @Update("UPDATE points_accounts SET points = points - #{points}, update_time = NOW() "
            + "WHERE user_id = #{userId} AND deleted = 0 AND points >= #{points}")
    int deduct(@Param("userId") Long userId, @Param("points") int points);

    @Update("UPDATE points_accounts SET points = points + #{points}, update_time = NOW() "
            + "WHERE user_id = #{userId} AND deleted = 0")
    int add(@Param("userId") Long userId, @Param("points") int points);
}
