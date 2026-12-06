package com.mall.common.enums;

/**
 * 支付方式：orders.pay_channel 存 code，展示用 desc。
 * 目前只有微信系两条通道；接余额/支付宝时往这里加值，别在业务代码里写字面量。
 */
public enum PayChannel {

    WECHAT_MP("mp-weixin", "微信支付（小程序）"),
    WECHAT_H5("h5", "微信支付（H5）");

    private final String code;
    private final String desc;

    PayChannel(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /** 前端传的 channel → 枚举；不认识返回 null（预支付那边会直接拒绝） */
    public static PayChannel ofCode(String code) {
        for (PayChannel item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /** 展示文案：空值或未知编码返回 null，前端不显示这一行 */
    public static String descOf(String code) {
        PayChannel channel = ofCode(code);
        return channel == null ? null : channel.getDesc();
    }
}