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
 * 付费会员套餐（对应 member_plans）：价格与权益全部走配置，前台下单只认这张表。
 */
@Data
@TableName("member_plans")
public class MemberPlan {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "套餐名称，如月卡/季卡/年卡")
    private String name;
    @Schema(description = "有效期天数，购买后按自然日累加")
    private Integer durationDays;
    @Schema(description = "售价（分）")
    private Integer price;
    @Schema(description = "是否免运费：0 否 1 是，与等级免邮取或")
    private Integer freeShipping;
    @Schema(description = "每月券包张数，0 表示不发")
    private Integer monthlyCouponCount;
    @Schema(description = "每月券包单张面额（分），0 门槛")
    private Integer monthlyCouponAmount;
    @Schema(description = "生日礼券面额（分），0 表示不送")
    private Integer birthdayCouponAmount;
    @Schema(description = "权益文案，仅用于展示")
    private String description;
    @Schema(description = "排序号，越小越靠前")
    private Integer sort;
    @Schema(description = "状态：1 上架 0 下架")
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