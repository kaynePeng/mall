package com.mall.common;

/**
 * 错误码：HTTP 状态码段用于鉴权与参数类问题，1xxx/2xxx/3xxx/4xxx 为业务段。
 * 前端 utils/request.ts 依赖 HTTP 401 触发重新登录，鉴权失败必须回 401 状态码。
 */
public enum ErrorCode {

    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限执行此操作"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "资源状态冲突"),
    SYSTEM_ERROR(500, "系统繁忙，请稍后重试"),
    NOT_IMPLEMENTED(501, "该能力尚未配置"),

    USER_INVALID_CODE(1001, "登录凭证无效"),
    USER_DISABLED(1002, "账号已停用"),
    USER_PHONE_REQUIRED(1003, "请先绑定手机号"),
    SMS_NOT_CONFIGURED(1004, "短信服务尚未配置"),
    SMS_CODE_INVALID(1005, "验证码错误或已过期"),
    SMS_TOO_FREQUENT(1006, "验证码发送过于频繁，请稍后再试"),
    SMS_SEND_FAILED(1007, "短信发送失败，请稍后重试"),
    MEMBER_LEVEL_NOT_FOUND(1008, "会员等级不存在"),
    MEMBER_LEVEL_ILLEGAL(1009, "等级门槛必须逐级递增"),
    MEMBER_PLAN_NOT_FOUND(1010, "会员套餐不存在"),
    MEMBER_PLAN_OFFLINE(1011, "会员套餐已下架"),
    MEMBER_ORDER_NOT_FOUND(1012, "会员订单不存在"),
    MEMBER_ORDER_STATUS_ILLEGAL(1013, "会员订单状态不允许该操作"),

    GOODS_NOT_FOUND(2001, "商品不存在或已下架"),
    GOODS_OFF_SHELF(2002, "商品已下架"),
    SKU_NOT_FOUND(2003, "规格不存在"),
    GOODS_STOCK_NOT_ENOUGH(2004, "库存不足"),

    ORDER_NOT_FOUND(3001, "订单不存在"),
    ORDER_STATUS_ILLEGAL(3002, "订单状态不允许该操作"),
    ORDER_AMOUNT_ILLEGAL(3003, "订单金额异常"),
    ORDER_ADDRESS_REQUIRED(3004, "请选择收货地址"),
    ORDER_EMPTY(3005, "没有可结算的商品"),
    ORDER_POINTS_NOT_ENOUGH(3006, "积分不足或账户不可用"),
    ORDER_SECKILL_UNAVAILABLE(3007, "秒杀活动不存在、未开始或已结束"),
    ORDER_SECKILL_LIMIT(3008, "已达到该秒杀活动的限购数量"),
    EXPRESS_NOT_CONFIGURED(3009, "物流查询服务尚未配置，暂不能刷新轨迹"),
    EXPRESS_QUERY_FAILED(3010, "物流轨迹查询失败，请稍后重试"),

    PAY_NOT_CONFIGURED(4001, "微信支付尚未配置，请在后台填写商户号与证书"),
    PAY_CREATE_FAILED(4002, "支付下单失败"),
    PAY_ALREADY_PAID(4003, "订单已支付"),
    PAY_SIGN_ERROR(4004, "支付回调验签失败"),
    REFUND_FAILED(4005, "微信退款申请失败"),
    REFUND_AMOUNT_ILLEGAL(4006, "退款金额超过可退余额"),

    AFTER_SALE_NOT_FOUND(5001, "售后单不存在"),
    AFTER_SALE_STATUS_ILLEGAL(5002, "售后单状态不允许该操作"),
    AFTER_SALE_EXISTS(5003, "该订单已有进行中的售后"),
    AFTER_SALE_NOT_ALLOWED(5004, "当前订单不支持申请售后"),
    REFUND_NOT_CONFIGURED(5005, "退款需在商户平台手工操作，本系统仅登记结果");

    private final int code;
    private final String defaultMessage;

    ErrorCode(int code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}


