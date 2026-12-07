package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "后台售后单")
@Data
public class AdminAfterSaleVO {

    @Schema(description = "售后单 id")
    private String id;
    @Schema(description = "售后单号")
    private String afterSaleNo;
    @Schema(description = "订单 id")
    private String orderId;
    @Schema(description = "订单号")
    private String orderNo;
    @Schema(description = "订单状态")
    private String orderStatus;
    @Schema(description = "订单实付（分）")
    private Integer orderPayAmount;
    @Schema(description = "订单已退款金额（分）")
    private Integer orderRefundedAmount;
    @Schema(description = "订单运营减免金额（分），扣磨损/不退运费的差额")
    private Integer orderWaivedAmount;
    @Schema(description = "订单行 id，整单售后为空")
    private String orderItemId;
    @Schema(description = "售后商品名称，整单售后为空")
    private String itemName;
    @Schema(description = "售后商品规格，整单售后为空")
    private String itemSpec;
    @Schema(description = "售后商品数量，整单售后为空")
    private Integer itemQuantity;
    @Schema(description = "收货人")
    private String receiverName;
    @Schema(description = "收货电话")
    private String receiverPhone;
    @Schema(description = "类型：refund_only/return_refund/exchange")
    private String type;
    @Schema(description = "原因编码")
    private String reason;
    @Schema(description = "补充描述")
    private String description;
    @Schema(description = "凭证图，逗号分隔")
    private String images;
    @Schema(description = "申请退款金额（分）")
    private Integer amount;
    @Schema(description = "实退金额（分），运营改小时小于申请金额；未退款时为空")
    private Integer actualAmount;
    @Schema(description = "本次应退金额（分，含运费规则），退款弹窗的默认值")
    private Integer refundableAmount;
    @Schema(description = "状态：pending/approved/rejected/returned/refunded/exchanged")
    private String status;
    @Schema(description = "换货物流公司")
    private String exchangeCompany;
    @Schema(description = "换货物流单号")
    private String exchangeTrackingNo;
    @Schema(description = "换货发出时间")
    private LocalDateTime exchangeShipTime;
    @Schema(description = "审核备注")
    private String auditRemark;
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;
    @Schema(description = "确认收到退货时间")
    private LocalDateTime returnTime;
    @Schema(description = "退款时间")
    private LocalDateTime refundTime;
    @Schema(description = "商户退款单号")
    private String refundNo;
    @Schema(description = "微信退款单号")
    private String refundId;
    @Schema(description = "申请时间")
    private LocalDateTime createTime;
}
