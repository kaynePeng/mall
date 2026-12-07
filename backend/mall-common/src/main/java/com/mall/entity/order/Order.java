package com.mall.entity.order;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单（对应 orders）。金额单位为分，状态取值见 schema.sql 注释。
 */
@Data
@TableName("orders")
public class Order {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "业务单号，支付回调以此为幂等键")
    private String orderNo;
    @Schema(description = "下单用户 id")
    private Long userId;
    @Schema(description = "状态：unpaid 待付款 paid 已付款 shipped 已发货 completed 已完成 closed 已关闭")
    private String status;
    @Schema(description = "商品总额（分）")
    private Integer totalAmount;
    @Schema(description = "优惠金额（分）")
    private Integer discountAmount;
    @Schema(description = "运费（分），满额免邮时为 0")
    private Integer freightAmount;
    @Schema(description = "应付金额（分），含运费")
    private Integer payAmount;
    @Schema(description = "已退款金额（分），累计到等于应付即整单退完")
    private Integer refundedAmount;
    @Schema(description = "运营减免金额（分），扣磨损/不退运费时与已退款一起算整单结清")
    private Integer waivedAmount;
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
    @Schema(description = "物流公司")
    private String company;
    @Schema(description = "物流单号")
    private String trackingNo;
    @Schema(description = "发货时间")
    private LocalDateTime shipTime;
    @Schema(description = "发货备注")
    private String shipRemark;
    @Schema(description = "微信支付交易号")
    private String transactionId;
    @Schema(description = "支付方式：mp-weixin 微信小程序支付 / h5 微信H5支付，未预支付时为空")
    private String payChannel;
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
    @Schema(description = "支付时间")
    private LocalDateTime payTime;
    @Schema(description = "关闭时间")
    private LocalDateTime closeTime;
    @Schema(description = "完成（确认收货）时间，售后时效以它为准")
    private LocalDateTime completedAt;
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建人")
    private String createdBy;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "修改人")
    private String updatedBy;
    @TableLogic
    @Schema(description = "逻辑删除：0 未删除 1 已删除")
    private Integer deleted;
}
