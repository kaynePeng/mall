package com.mall.entity.order;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 售后单（对应 after_sales）。V1.0 仅整单售后，金额单位为分。
 */
@Data
@TableName("after_sales")
public class AfterSale {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "售后单号")
    private String afterSaleNo;
    @Schema(description = "关联订单 id")
    private Long orderId;
    @Schema(description = "关联订单行 id（整单售后为空）")
    private Long orderItemId;
    @Schema(description = "申请人用户 id")
    private Long userId;
    @Schema(description = "类型：refund_only 仅退款 / return_refund 退货退款 / exchange 换货")
    private String type;
    @Schema(description = "申请原因编码")
    private String reason;
    @Schema(description = "补充描述")
    private String description;
    @Schema(description = "凭证图 URL，逗号分隔")
    private String images;
    @Schema(description = "申请退款金额（分）")
    private Integer amount;
    @Schema(description = "状态：pending 待审核 / approved 已通过 / rejected 已拒绝 / returned 已收到退货 / refunding 退款处理中 / refunded 已退款 / exchanged 已换货发出")
    private String status;
    @Schema(description = "商户退款单号（原路退回时生成）")
    private String refundNo;
    @Schema(description = "实退金额（分），运营扣磨损时小于申请金额；为空表示按应退全额")
    private Integer actualAmount;
    @Schema(description = "微信退款单号")
    private String refundId;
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
    @Schema(description = "登记退款时间")
    private LocalDateTime refundTime;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
    @Schema(description = "创建人")
    private String createdBy;
    @Schema(description = "更新人")
    private String updatedBy;
    @TableLogic
    @Schema(description = "是否删除：1 是 / 0 否")
    private Integer deleted;
}
