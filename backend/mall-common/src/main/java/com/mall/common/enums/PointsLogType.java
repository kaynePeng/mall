package com.mall.common.enums;

/**
 * 积分流水类型：spend 抵扣 / earn 支付赠送 / refund 退回。
 */
public enum PointsLogType {

    SPEND("spend", "下单抵扣"),
    EARN("earn", "支付赠送"),
    REFUND("refund", "退回"),
    REVOKE("revoke", "退款扣回");

    private final String code;
    private final String desc;

    PointsLogType(String code, String desc) {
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