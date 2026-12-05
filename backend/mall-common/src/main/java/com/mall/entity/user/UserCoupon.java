package com.mall.entity.user;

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
 * 用户优惠券（对应 user_coupons）。discount / threshold 单位为分。
 */
@Data
@TableName("user_coupons")
public class UserCoupon {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "券模板 id，后台发放时写入")
    private Long templateId;
    @Schema(description = "所属用户 id")
    private Long userId;
    @Schema(description = "券名称")
    private String title;
    @Schema(description = "抵扣金额（分）")
    private Integer discount;
    @Schema(description = "使用门槛（分），0 表示无门槛")
    private Integer threshold;
    @Schema(description = "生效时间")
    private LocalDateTime startTime;
    @Schema(description = "失效时间")
    private LocalDateTime endTime;
    @Schema(description = "状态：valid 可用 used 已用 expired 已过期")
    private String status;
    @Schema(description = "核销订单 id")
    private Long orderId;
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
