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
 * 会员权益发放记录（对应 member_benefit_logs）：uk_user_type_period 保证定时任务重跑不多发。
 */
@Data
@TableName("member_benefit_logs")
public class MemberBenefitLog {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "用户 id")
    private Long userId;
    @Schema(description = "类型：monthly_coupon 每月券包 / birthday_coupon 生日礼")
    private String type;
    @Schema(description = "周期：券包 2026-12，生日礼 2026")
    private String period;
    @Schema(description = "发放的优惠券 id")
    private Long couponId;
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