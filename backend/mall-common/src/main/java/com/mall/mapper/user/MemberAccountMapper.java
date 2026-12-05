package com.mall.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.user.MemberAccount;
import org.apache.ibatis.annotations.Param;

/**
 * 会员账户。成长值/等级 SQL 在 resources/mapper/user/MemberAccountMapper.xml。
 */
public interface MemberAccountMapper extends BaseMapper<MemberAccount> {

    int ensureAccount(@Param("userId") Long userId);

    /** 累加成长值：原子 SQL，避免并发支付各算各的 */
    int addGrowth(@Param("userId") Long userId, @Param("growth") int growth);

    /** 扣减成长值：退款扣回时用，扣到 0 为止 */
    int deductGrowth(@Param("userId") Long userId, @Param("growth") int growth);

    int updateLevel(@Param("userId") Long userId, @Param("level") int level);
}