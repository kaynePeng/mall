package com.mall.service.coupon.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.CouponStatus;
import com.mall.dto.marketing.CouponCenterVO;
import com.mall.entity.marketing.CouponTemplate;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.marketing.CouponTemplateMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.service.coupon.CouponCenterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponCenterServiceImpl implements CouponCenterService {

    private final CouponTemplateMapper templateMapper;
    private final UserCouponMapper couponMapper;


    public List<CouponCenterVO> list(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<CouponTemplate> templates = templateMapper.selectList(new LambdaQueryWrapper<CouponTemplate>()
                .eq(CouponTemplate::getStatus, 1)
                .le(CouponTemplate::getStartTime, now)
                .ge(CouponTemplate::getEndTime, now)
                .orderByAsc(CouponTemplate::getThreshold)
                .orderByAsc(CouponTemplate::getId));
        return templates.stream().map(t -> toVO(t, userId)).toList();
    }

    @Transactional
    public void claim(Long userId, Long templateId) {
        // 锁住模板行：限领与发行量的「先查后插」在并发下会超发，靠行锁把同一张券的领取串行化
        CouponTemplate template = templateMapper.selectForUpdate(templateId);
        if (template == null || template.getStatus() == null || template.getStatus() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "优惠券不存在或已停用");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(template.getStartTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "优惠券还未开始领取");
        }
        if (now.isAfter(template.getEndTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "优惠券已过期");
        }
        int limit = perUserLimit(template);
        if (countByUser(templateId, userId) >= limit) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "已达到每人限领 " + limit + " 张");
        }
        int quota = template.getTotalQty() == null ? 0 : template.getTotalQty();
        long issued = countIssued(templateId);
        if (quota > 0 && issued >= quota) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "优惠券已领完");
        }
        UserCoupon coupon = new UserCoupon();
        coupon.setTemplateId(template.getId());
        coupon.setUserId(userId);
        coupon.setTitle(template.getTitle());
        coupon.setDiscount(template.getDiscount());
        coupon.setThreshold(template.getThreshold());
        coupon.setStartTime(template.getStartTime());
        coupon.setEndTime(template.getEndTime());
        coupon.setStatus(CouponStatus.VALID.getCode());
        couponMapper.insert(coupon);
    }

    private CouponCenterVO toVO(CouponTemplate template, Long userId) {
        int quota = template.getTotalQty() == null ? 0 : template.getTotalQty();
        long issued = countIssued(template.getId());
        int limit = perUserLimit(template);
        CouponCenterVO vo = new CouponCenterVO();
        vo.setId(template.getId());
        vo.setTitle(template.getTitle());
        vo.setDiscount(template.getDiscount());
        vo.setThreshold(template.getThreshold());
        vo.setPerUserLimit(limit);
        vo.setRemaining(quota > 0 ? Math.max(0, quota - (int) issued) : -1);
        vo.setSoldOut(quota > 0 && issued >= quota);
        vo.setClaimed(userId != null && countByUser(template.getId(), userId) >= limit);
        vo.setStartAt(template.getStartTime());
        vo.setEndAt(template.getEndTime());
        return vo;
    }

    private int perUserLimit(CouponTemplate template) {
        return template.getPerUserLimit() == null || template.getPerUserLimit() <= 0
                ? 1 : template.getPerUserLimit();
    }

    private long countIssued(Long templateId) {
        return couponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getTemplateId, templateId));
    }

    private long countByUser(Long templateId, Long userId) {
        return couponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getTemplateId, templateId)
                .eq(UserCoupon::getUserId, userId));
    }
}