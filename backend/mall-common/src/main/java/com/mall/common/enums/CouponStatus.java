package com.mall.common.enums;

/**
 * 用户优惠券状态：valid 可用 / used 已使用 / expired 已过期。
 */
public enum CouponStatus {

    VALID("valid", "可用"),
    USED("used", "已使用"),
    EXPIRED("expired", "已过期");

    private final String code;
    private final String desc;

    CouponStatus(String code, String desc) {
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