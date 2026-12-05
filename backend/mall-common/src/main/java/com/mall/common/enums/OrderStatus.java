package com.mall.common.enums;

/**
 * 订单状态：unpaid → paid → shipped → completed，unpaid → closed。
 * 状态只能经 service 按此顺序流转，禁止直接写字符串。
 */
public enum OrderStatus {

    UNPAID("unpaid", "待付款"),
    PAID("paid", "已付款"),
    SHIPPED("shipped", "已发货"),
    COMPLETED("completed", "已完成"),
    CLOSED("closed", "已关闭");

    private final String code;
    private final String desc;

    OrderStatus(String code, String desc) {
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