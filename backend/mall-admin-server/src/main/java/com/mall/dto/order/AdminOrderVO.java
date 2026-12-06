package com.mall.dto.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "后台订单列表/详情")
@Data
public class AdminOrderVO {

    @Schema(description = "订单 id")
    private String id;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "下单用户 id")
    private String userId;

    @Schema(description = "状态：unpaid/paid/shipped/completed/closed")
    private String status;

    @Schema(description = "商品总额（分）")
    private Integer totalAmount;

    @Schema(description = "优惠金额（分）")
    private Integer discountAmount;

    @Schema(description = "运费（分）")
    private Integer freightAmount;

    @Schema(description = "实付金额（分，含运费）")
    private Integer payAmount;

    @Schema(description = "已退款金额（分）")
    private Integer refundedAmount;

    @Schema(description = "收货人")
    private String receiverName;

    @Schema(description = "收货电话")
    private String receiverPhone;

    @Schema(description = "收货地址快照")
    private String receiverAddress;

    @Schema(description = "买家备注")
    private String remark;

    @Schema(description = "后台备注")
    private String adminRemark;

    @Schema(description = "微信支付交易号")
    private String transactionId;

    @Schema(description = "物流公司")
    private String company;

    @Schema(description = "物流单号")
    private String trackingNo;

    @Schema(description = "发货时间")
    private LocalDateTime shipTime;

    @Schema(description = "发货备注")
    private String shipRemark;

    @Schema(description = "下单时间")
    private LocalDateTime createTime;

    @Schema(description = "支付时间")
    private LocalDateTime payTime;

    @Schema(description = "支付方式文案，如「微信支付（小程序）」；未支付为空")
    private String payChannelText;

    @Schema(description = "关闭时间")
    private LocalDateTime closeTime;

    @Schema(description = "商品明细")
    private List<AdminOrderItemVO> items;
}
