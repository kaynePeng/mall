package com.mall.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.user.UserCoupon;
import org.apache.ibatis.annotations.Param;

/**
 * 用户优惠券。使用与归还的 SQL 在 resources/mapper/user/UserCouponMapper.xml。
 */
public interface UserCouponMapper extends BaseMapper<UserCoupon> {

    /**
     * 核销：只有本人且仍是可用状态的券会改成功，返回 0 表示已被别的地方用掉（并发下单），
     * 由调用方抛业务异常回滚，避免一张券被两笔订单同时用掉。
     */
    int markUsed(@Param("id") Long id, @Param("userId") Long userId, @Param("orderId") Long orderId);

    /**
     * 整单退完放回：按订单找回已使用的券，已过期的直接置为 expired，返回影响行数。
     * 过期判断放在 SQL 里，不用先查出来再算。
     */
    int releaseByOrderId(@Param("orderId") Long orderId);
}