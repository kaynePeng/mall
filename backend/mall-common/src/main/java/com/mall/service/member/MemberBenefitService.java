package com.mall.service.member;

import com.mall.entity.member.MemberPlan;

/**
 * 会员权益发放：券包按月、生日礼按年，靠 member_benefit_logs 唯一键去重，任务重跑不会多发。
 */
public interface MemberBenefitService {

    /** 发当月券包；当月已发过、套餐未配券包时直接跳过 */
    void issueMonthlyCoupon(Long userId, MemberPlan plan);

    /** 每月 1 号：给所有生效中的卡补发当月券包，返回实际发放人数 */
    int issueMonthlyForAll();

    /** 每天：给当天生日且卡生效的用户发生日礼券，返回发放张数 */
    int issueBirthdayCoupons();
}