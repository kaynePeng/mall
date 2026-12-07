package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.member.MemberLevelRuleReq;
import com.mall.dto.member.MemberLevelRuleVO;
import com.mall.entity.member.MemberLevelRule;
import com.mall.mapper.member.MemberLevelRuleMapper;
import com.mall.service.member.MemberLevelRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberLevelRuleServiceImpl implements MemberLevelRuleService {

    private final MemberLevelRuleMapper ruleMapper;

    @Override
    public List<MemberLevelRuleVO> list() {
        return ruleMapper.selectList(new LambdaQueryWrapper<MemberLevelRule>()
                        .orderByAsc(MemberLevelRule::getLevel))
                .stream().map(MemberLevelRuleServiceImpl::toVO).toList();
    }

    @Override
    @Transactional
    public void update(Long id, MemberLevelRuleReq req) {
        MemberLevelRule rule = ruleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ErrorCode.MEMBER_LEVEL_NOT_FOUND);
        }
        // 等级固定，门槛必须落在上一级与下一级之间，否则等级会出现空洞或重叠
        List<MemberLevelRule> all = ruleMapper.selectList(new LambdaQueryWrapper<MemberLevelRule>()
                .orderByAsc(MemberLevelRule::getLevel));
        checkThreshold(rule.getLevel(), req.getGrowthThreshold(), all);

        rule.setName(req.getName().trim());
        rule.setGrowthThreshold(req.getGrowthThreshold());
        rule.setPointsRate(req.getPointsRate());
        rule.setDiscountRate(req.getDiscountRate());
        rule.setFreeShipping(req.getFreeShipping());
        rule.setBenefitDesc(req.getBenefitDesc());
        ruleMapper.updateById(rule);
    }

    private void checkThreshold(int level, int threshold, List<MemberLevelRule> all) {
        if (level <= 1 && threshold != 0) {
            throw new BusinessException(ErrorCode.MEMBER_LEVEL_ILLEGAL, "普通会员门槛固定为 0");
        }
        for (MemberLevelRule other : all) {
            int otherLevel = other.getLevel();
            int otherThreshold = other.getGrowthThreshold() == null ? 0 : other.getGrowthThreshold();
            if (otherLevel < level && threshold <= otherThreshold) {
                throw new BusinessException(ErrorCode.MEMBER_LEVEL_ILLEGAL,
                        "门槛需大于「" + other.getName() + "」的 " + otherThreshold);
            }
            if (otherLevel > level && threshold >= otherThreshold) {
                throw new BusinessException(ErrorCode.MEMBER_LEVEL_ILLEGAL,
                        "门槛需小于「" + other.getName() + "」的 " + otherThreshold);
            }
        }
    }

    private static MemberLevelRuleVO toVO(MemberLevelRule rule) {
        MemberLevelRuleVO vo = new MemberLevelRuleVO();
        vo.setId(rule.getId());
        vo.setLevel(rule.getLevel());
        vo.setName(rule.getName());
        vo.setGrowthThreshold(rule.getGrowthThreshold());
        vo.setPointsRate(rule.getPointsRate());
        vo.setDiscountRate(rule.getDiscountRate());
        vo.setFreeShipping(rule.getFreeShipping());
        vo.setBenefitDesc(rule.getBenefitDesc());
        return vo;
    }
}