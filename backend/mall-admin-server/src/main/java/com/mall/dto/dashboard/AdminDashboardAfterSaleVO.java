package com.mall.dto.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "看板最近售后")
@Data
public class AdminDashboardAfterSaleVO {

    @Schema(description = "售后单 id")
    private String id;
    @Schema(description = "售后单号")
    private String afterSaleNo;
    @Schema(description = "订单号")
    private String orderNo;
    @Schema(description = "类型：refund_only 仅退款 / return_refund 退货退款")
    private String type;
    @Schema(description = "退款金额（分）")
    private Integer amount;
    @Schema(description = "状态：pending/approved/rejected/returned/refunded")
    private String status;
    @Schema(description = "申请时间")
    private LocalDateTime createTime;
}
