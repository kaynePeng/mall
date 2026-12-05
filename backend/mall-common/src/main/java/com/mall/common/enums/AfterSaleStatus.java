package com.mall.common.enums;

/**
 * 售后单状态：pending 待审核 → approved / rejected；approved 收货后 returned；
 * 退款类登记退款后 refunded，换货类发出后 exchanged。
 */
public enum AfterSaleStatus {

    PENDING("pending", "待审核"),
    APPROVED("approved", "审核通过"),
    REJECTED("rejected", "审核拒绝"),
    RETURNED("returned", "已退货"),
    REFUNDED("refunded", "已退款"),
    EXCHANGED("exchanged", "已换货发出");

    private final String code;
    private final String desc;

    AfterSaleStatus(String code, String desc) {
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