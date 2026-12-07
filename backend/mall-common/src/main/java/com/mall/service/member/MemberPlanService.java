package com.mall.service.member;

import com.mall.dto.member.MemberPlanReq;
import com.mall.dto.member.MemberPlanVO;
import com.mall.entity.member.MemberPlan;

import java.util.List;

/**
 * 付费会员套餐：价格与权益走 member_plans，C 端购买与后台维护共用。
 */
public interface MemberPlanService {

    /** onlyEnabled=true 只返回上架套餐（C 端），false 返回全部（后台） */
    List<MemberPlanVO> list(boolean onlyEnabled);

    /** 后台维护：只改配置，对已售出的卡不追溯 */
    MemberPlanVO update(Long id, MemberPlanReq req);

    /** 下单取套餐：不存在或已下架直接报错，避免按脏数据收款 */
    MemberPlan requireEnabled(Long id);
}