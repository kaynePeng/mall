package com.mall.service.coupon;

/**
 * 优惠券状态维护：把已过有效期的可用券落库为 expired，避免后台按状态筛选时失真。
 */
public interface CouponExpireService {

    /** 将 status=valid 且 end_time 早于当前时间的券置为 expired，返回影响行数 */
    int expireOverdue();
}