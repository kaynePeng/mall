package com.mall.dto.dashboard;

import com.mall.dto.order.AdminOrderVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台经营看板")
@Data
public class AdminDashboardVO {

    @Schema(description = "今日支付订单数")
    private Long todayOrderCount;
    @Schema(description = "今日销售额（分）")
    private Long todayAmount;
    @Schema(description = "待发货订单数")
    private Long pendingShipCount;
    @Schema(description = "待处理售后数")
    private Long pendingAfterSaleCount;
    @Schema(description = "今日退款金额（分）")
    private Long todayRefundAmount;
    @Schema(description = "今日退款笔数")
    private Long todayRefundCount;
    @Schema(description = "累计退款金额（分）")
    private Long totalRefundAmount;
    @Schema(description = "最近售后")
    private List<AdminDashboardAfterSaleVO> recentAfterSales;
    @Schema(description = "会员总数")
    private Long memberCount;
    @Schema(description = "在售商品数")
    private Long goodsCount;
    @Schema(description = "近 7 日销售趋势")
    private List<AdminSalesDayVO> trend;
    @Schema(description = "最新订单")
    private List<AdminOrderVO> recentOrders;
}
