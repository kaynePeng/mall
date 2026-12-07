package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.member.MemberPlanReq;
import com.mall.dto.member.MemberPlanVO;
import com.mall.entity.member.MemberPlan;
import com.mall.mapper.member.MemberPlanMapper;
import com.mall.service.member.MemberPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberPlanServiceImpl implements MemberPlanService {

    private final MemberPlanMapper planMapper;

    public List<MemberPlanVO> list(boolean onlyEnabled) {
        List<MemberPlan> plans = planMapper.selectList(new LambdaQueryWrapper<MemberPlan>()
                .eq(onlyEnabled, MemberPlan::getStatus, 1)
                .orderByAsc(MemberPlan::getSort)
                .orderByAsc(MemberPlan::getId));
        return plans.stream().map(this::toVO).toList();
    }

    @Transactional
    public MemberPlanVO update(Long id, MemberPlanReq req) {
        MemberPlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException(ErrorCode.MEMBER_PLAN_NOT_FOUND);
        }
        plan.setName(req.getName().trim());
        plan.setDurationDays(req.getDurationDays());
        plan.setPrice(req.getPrice());
        plan.setFreeShipping(req.getFreeShipping() == null ? 0 : req.getFreeShipping());
        plan.setMonthlyCouponCount(zeroIfNull(req.getMonthlyCouponCount()));
        plan.setMonthlyCouponAmount(zeroIfNull(req.getMonthlyCouponAmount()));
        plan.setBirthdayCouponAmount(zeroIfNull(req.getBirthdayCouponAmount()));
        plan.setDescription(req.getDescription());
        plan.setSort(zeroIfNull(req.getSort()));
        plan.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        planMapper.updateById(plan);
        return toVO(planMapper.selectById(id));
    }

    public MemberPlan requireEnabled(Long id) {
        MemberPlan plan = id == null ? null : planMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException(ErrorCode.MEMBER_PLAN_NOT_FOUND);
        }
        if (!Integer.valueOf(1).equals(plan.getStatus())) {
            throw new BusinessException(ErrorCode.MEMBER_PLAN_OFFLINE);
        }
        return plan;
    }

    private int zeroIfNull(Integer value) {
        return value == null ? 0 : value;
    }

    private MemberPlanVO toVO(MemberPlan plan) {
        MemberPlanVO vo = new MemberPlanVO();
        vo.setId(plan.getId());
        vo.setName(plan.getName());
        vo.setDurationDays(plan.getDurationDays());
        vo.setPrice(plan.getPrice());
        vo.setFreeShipping(plan.getFreeShipping());
        vo.setMonthlyCouponCount(plan.getMonthlyCouponCount());
        vo.setMonthlyCouponAmount(plan.getMonthlyCouponAmount());
        vo.setBirthdayCouponAmount(plan.getBirthdayCouponAmount());
        vo.setDescription(plan.getDescription());
        vo.setSort(plan.getSort());
        vo.setStatus(plan.getStatus());
        return vo;
    }
}