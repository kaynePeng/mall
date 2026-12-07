package com.mall.common.enums;

/**
 * 会员卡购买订单状态：unpaid 待支付 / paid 已支付 / closed 已关闭。
 */
public enum MemberOrderStatus {

    UNPAID("unpaid", "待支付"),
    PAID("paid", "已支付"),
    CLOSED("closed", "已关闭");

    private final String code;
    private final String desc;

    MemberOrderStatus(String code, String desc) {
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