package com.mall.service.marketing;

import com.mall.dto.marketing.AdminCouponIssueReq;
import com.mall.dto.marketing.AdminCouponReq;
import com.mall.dto.marketing.AdminCouponVO;

import java.util.List;

/**
 * 管理端优惠券模板维护与发放。
 */
public interface AdminCouponService {

    List<AdminCouponVO> list();

    Long save(AdminCouponReq req);

    void updateStatus(Long id, Integer status);

    void delete(Long id);

    int issue(Long id, AdminCouponIssueReq req);
}
