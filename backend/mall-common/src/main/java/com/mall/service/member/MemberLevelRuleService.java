package com.mall.service.member;

import com.mall.dto.member.MemberLevelRuleReq;
import com.mall.dto.member.MemberLevelRuleVO;

import java.util.List;

/** 会员等级规则：后台维护门槛与权益，C 端只读展示 */
public interface MemberLevelRuleService {

    /** 全部等级，按 level 升序 */
    List<MemberLevelRuleVO> list();

    /** 修改单个等级；门槛必须严格大于上一级、小于下一级 */
    void update(Long id, MemberLevelRuleReq req);
}