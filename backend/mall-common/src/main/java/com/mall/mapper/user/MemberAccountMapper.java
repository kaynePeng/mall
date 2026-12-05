package com.mall.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.MemberAccount;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface MemberAccountMapper extends BaseMapper<MemberAccount> {

    @Insert("INSERT IGNORE INTO member_accounts (user_id, level, growth_value, create_time, update_time, deleted) "
            + "VALUES (#{userId}, 1, 0, NOW(), NOW(), 0)")
    int ensureAccount(@Param("userId") Long userId);

    /** 累加成长值：原子 SQL，避免并发支付各算各的 */
    @Update("UPDATE member_accounts SET growth_value = growth_value + #{growth}, update_time = NOW() "
            + "WHERE user_id = #{userId} AND deleted = 0")
    int addGrowth(@Param("userId") Long userId, @Param("growth") int growth);

    @Update("UPDATE member_accounts SET level = #{level}, update_time = NOW() "
            + "WHERE user_id = #{userId} AND deleted = 0")
    int updateLevel(@Param("userId") Long userId, @Param("level") int level);
}
