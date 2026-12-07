package com.mall.common.enums;

/**
 * 会员卡状态：active 生效中 / expired 已过期。
 */
public enum SubscriptionStatus {

    ACTIVE("active", "生效中"),
    EXPIRED("expired", "已过期");

    private final String code;
    private final String desc;

    SubscriptionStatus(String code, String desc) {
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