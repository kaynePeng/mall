package com.mall.entity.marketing;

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
 * 优惠券模板（对应 coupon_templates）。后台建券后按模板发放到 user_coupons。
 */
@Data
@TableName("coupon_templates")
public class CouponTemplate {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "券名称")
    private String title;
    @Schema(description = "抵扣金额（分）")
    private Integer discount;
    @Schema(description = "使用门槛（分），0 表示无门槛")
    private Integer threshold;
    @Schema(description = "发放总量（张），0 表示不限")
    private Integer totalQty;
    @Schema(description = "每人限领张数，默认 1")
    private Integer perUserLimit;
    @Schema(description = "生效时间")
    private LocalDateTime startTime;
    @Schema(description = "失效时间")
    private LocalDateTime endTime;
    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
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
