package com.mall.dto.order;

import com.mall.dto.user.AddressVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "订单")
@Data
public class OrderVO {

    @Schema(description = "订单 id")
    private String id;

    @Schema(description = "业务单号")
    private String orderNo;

    @Schema(description = "状态：unpaid/paid/shipped/completed/closed")
    private String status;

    @Schema(description = "商品明细")
    private List<OrderItemVO> items;

    @Schema(description = "商品总额（分）")
    private Integer totalAmount;

    @Schema(description = "优惠金额（分）")
    private Integer discountAmount;

    @Schema(description = "运费（分）")
    private Integer freightAmount;

    @Schema(description = "秒杀活动 id")
    private String seckillId;

    @Schema(description = "使用积分数量")
    private Integer pointsUsed;

    @Schema(description = "积分抵扣金额（分）")
    private Integer pointsDiscount;

    @Schema(description = "应付金额（分）")
    private Integer payAmount;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "支付时间")
    private LocalDateTime payTime;

    @Schema(description = "收货地址快照")
    private AddressVO address;

    @Schema(description = "买家备注")
    private String remark;

    @Schema(description = "物流公司")
    private String company;

    @Schema(description = "物流单号")
    private String trackingNo;

    @Schema(description = "发货时间")
    private LocalDateTime shipTime;

    @Schema(description = "发货备注")
    private String shipRemark;
}
