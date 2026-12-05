package com.mall.service.coupon.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mall.common.enums.CouponStatus;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.service.coupon.CouponExpireService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CouponExpireServiceImpl implements CouponExpireService {

    private final UserCouponMapper userCouponMapper;

    public int expireOverdue() {
        return userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getStatus, CouponStatus.VALID.getCode())
                .lt(UserCoupon::getEndTime, LocalDateTime.now())
                .set(UserCoupon::getStatus, CouponStatus.EXPIRED.getCode()));
    }
}