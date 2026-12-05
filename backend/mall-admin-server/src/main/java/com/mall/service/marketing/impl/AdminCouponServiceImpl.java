package com.mall.service.marketing.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.CouponStatus;
import com.mall.dto.marketing.AdminCouponIssueReq;
import com.mall.dto.marketing.AdminCouponReq;
import com.mall.dto.marketing.AdminCouponVO;
import com.mall.entity.marketing.CouponTemplate;
import com.mall.entity.user.User;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.marketing.CouponTemplateMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.marketing.AdminCouponService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminCouponServiceImpl implements AdminCouponService {

    private final CouponTemplateMapper templateMapper;
    private final UserMapper userMapper;
    private final UserCouponMapper couponMapper;


    public List<AdminCouponVO> list() {
        return templateMapper.selectList(new LambdaQueryWrapper<CouponTemplate>()
                        .orderByDesc(CouponTemplate::getId))
                .stream().map(t -> {
                    AdminCouponVO vo = new AdminCouponVO();
                    vo.setId(t.getId());
                    vo.setTitle(t.getTitle());
                    vo.setDiscount(t.getDiscount());
                    vo.setThreshold(t.getThreshold());
                    vo.setTotalQty(t.getTotalQty());
                    vo.setPerUserLimit(t.getPerUserLimit());
                    vo.setStartTime(t.getStartTime());
                    vo.setEndTime(t.getEndTime());
                    vo.setStatus(t.getStatus());
                    vo.setIssuedCount(couponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                            .eq(UserCoupon::getTemplateId, t.getId())));
                    return vo;
                }).toList();
    }

    @Transactional
    public Long save(AdminCouponReq req) {
        if (req.getEndTime().isBefore(req.getStartTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "失效时间必须晚于生效时间");
        }
        CouponTemplate template = req.getId() == null ? new CouponTemplate() : templateMapper.selectById(req.getId());
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "优惠券模板不存在");
        }
        template.setTitle(req.getTitle().trim());
        template.setDiscount(req.getDiscount());
        template.setThreshold(req.getThreshold() == null ? 0 : req.getThreshold());
        template.setTotalQty(req.getTotalQty() == null ? 0 : req.getTotalQty());
        template.setPerUserLimit(req.getPerUserLimit() == null ? 1 : req.getPerUserLimit());
        template.setStartTime(req.getStartTime());
        template.setEndTime(req.getEndTime());
        template.setStatus(req.getStatus() == null ? 1 : requireStatus(req.getStatus()));
        if (template.getId() == null) {
            templateMapper.insert(template);
        } else {
            templateMapper.updateById(template);
        }
        return template.getId();
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        CouponTemplate template = requireTemplate(id);
        template.setStatus(requireStatus(status));
        templateMapper.updateById(template);
    }

    @Transactional
    public void delete(Long id) {
        requireTemplate(id);
        templateMapper.deleteById(id);
    }

    @Transactional
    public int issue(Long id, AdminCouponIssueReq req) {
        CouponTemplate template = requireTemplate(id);
        if (template.getStatus() == null || template.getStatus() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "优惠券已停用，不能发放");
        }
        // total_qty = 0 表示不限量；限量时按「已发放总数」封顶，超出的用户这一轮不发
        int quota = template.getTotalQty() == null ? 0 : template.getTotalQty();
        long issuedTotal = couponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getTemplateId, template.getId()));
        if (quota > 0 && issuedTotal >= quota) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "优惠券已发完，当前已发 " + issuedTotal + " 张");
        }
        List<User> targets;
        if (req != null && req.getUserId() != null) {
            User user = userMapper.selectById(req.getUserId());
            if (user == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
            }
            targets = List.of(user);
        } else {
            targets = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getStatus, 1));
        }
        int issued = 0;
        for (User user : targets) {
            if (quota > 0 && issuedTotal + issued >= quota) {
                break;
            }
            long exists = couponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                    .eq(UserCoupon::getTemplateId, template.getId())
                    .eq(UserCoupon::getUserId, user.getId()));
            if (exists > 0) {
                continue;
            }
            UserCoupon coupon = new UserCoupon();
            coupon.setTemplateId(template.getId());
            coupon.setUserId(user.getId());
            coupon.setTitle(template.getTitle());
            coupon.setDiscount(template.getDiscount());
            coupon.setThreshold(template.getThreshold());
            coupon.setStartTime(template.getStartTime());
            coupon.setEndTime(template.getEndTime());
            coupon.setStatus(CouponStatus.VALID.getCode());
            couponMapper.insert(coupon);
            issued++;
        }
        return issued;
    }

    private CouponTemplate requireTemplate(Long id) {
        CouponTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "优惠券模板不存在");
        }
        return template;
    }

    private int requireStatus(Integer status) {
        if (status == null || status < 0 || status > 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态只能是 1 启用 或 0 停用");
        }
        return status;
    }
}
