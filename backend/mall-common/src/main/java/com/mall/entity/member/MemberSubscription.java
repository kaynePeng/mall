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
 * 会员卡订阅（对应 member_subscriptions）：一个用户一条，续费只把 end_time 往后加。
 */
@Data
@TableName("member_subscriptions")
public class MemberSubscription {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "用户 id")
    private Long userId;
    @Schema(description = "当前套餐 id")
    private Long planId;
    @Schema(description = "套餐名称快照")
    private String planName;
    @Schema(description = "生效时间")
    private LocalDateTime startTime;
    @Schema(description = "到期时间")
    private LocalDateTime endTime;
    @Schema(description = "状态：active 生效 / expired 已过期")
    private String status;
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