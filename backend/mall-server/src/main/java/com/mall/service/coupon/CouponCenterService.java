package com.mall.service.coupon;

import com.mall.dto.marketing.CouponCenterVO;

import java.util.List;

/**
 * C 端领券中心：只处理「用户主动领取」，后台定向发放仍在管理端。
 */
public interface CouponCenterService {

    List<CouponCenterVO> list(Long userId);

    void claim(Long userId, Long templateId);
}