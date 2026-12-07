package com.mall.dto.member;

import com.mall.dto.order.PayVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 购买会员卡：下单返回订单号与预支付参数，前端拿到 pay 直接拉起微信支付 */
@Schema(description = "购买会员卡")
@Data
public class MemberOrderVO {

    @Schema(description = "会员订单号")
    private String orderNo;
    @Schema(description = "支付金额（分）")
    private Integer amount;
    @Schema(description = "状态：unpaid 待支付 / paid 已支付 / closed 已关闭")
    private String status;
    @Schema(description = "预支付参数：小程序用 JSAPI 字段，H5 用 mwebUrl")
    private PayVO pay;
}