package com.mall.common.enums;

/**
 * 会员权益发放类型：券包按月发、生日礼按年发，配合唯一键保证不重发。
 */
public enum MemberBenefitType {

    MONTHLY_COUPON("monthly_coupon", "每月券包"),
    BIRTHDAY_COUPON("birthday_coupon", "生日礼");

    private final String code;
    private final String desc;

    MemberBenefitType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}