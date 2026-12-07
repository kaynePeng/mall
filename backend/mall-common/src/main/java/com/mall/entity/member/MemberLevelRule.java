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
 * 会员等级规则（对应 member_level_rules）：等级固定 1~4，可以改门槛、名称、积分倍率、折扣与免邮。
 */
@Data
@TableName("member_level_rules")
public class MemberLevelRule {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "等级：1 普通 2 银卡 3 金卡 4 钻石")
    private Integer level;
    @Schema(description = "等级名称")
    private String name;
    @Schema(description = "累计成长值门槛，达到即升级")
    private Integer growthThreshold;
    @Schema(description = "积分赠送倍率×100：120 即 1.2 倍，100 为不打折")
    private Integer pointsRate;
    @Schema(description = "会员折扣×100：95 即 95 折，100 为原价")
    private Integer discountRate;
    @Schema(description = "是否免运费：0 否 1 是")
    private Integer freeShipping;
    @Schema(description = "权益文案，仅用于展示")
    private String benefitDesc;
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