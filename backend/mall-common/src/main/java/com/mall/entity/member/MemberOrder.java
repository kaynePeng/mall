package com.mall.entity.member;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员卡购买订单（对应 member_orders）：支付结果以微信回调为准，paid 之后才开通/续期。
 */
@Data
@TableName("member_orders")
public class MemberOrder {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "会员订单号，M 开头，用于微信 out_trade_no")
    private String orderNo;
    @Schema(description = "用户 id")
    private Long userId;
    @Schema(description = "套餐 id")
    private Long planId;
    @Schema(description = "套餐名称快照")
    private String planName;
    @Schema(description = "有效期天数快照，改套餐后老订单口径不变")
    private Integer durationDays;
    @Schema(description = "支付金额（分）")
    private Integer amount;
    @Schema(description = "状态：unpaid 待支付 / paid 已支付 / closed 已关闭")
    private String status;
    @Schema(description = "支付渠道：mp-weixin / h5")
    private String payChannel;
    @Schema(description = "支付完成时间")
    private LocalDateTime payTime;
    @Schema(description = "微信支付交易号")
    private String transactionId;
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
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