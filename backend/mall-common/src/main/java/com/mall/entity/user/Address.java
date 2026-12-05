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
 * 收货地址（对应 addresses）。isDefault 为 1/0。
 */
@Data
@TableName("addresses")
public class Address {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "所属用户 id")
    private Long userId;
    @Schema(description = "收货人")
    private String name;
    @Schema(description = "联系电话")
    private String phone;
    @Schema(description = "省")
    private String province;
    @Schema(description = "市")
    private String city;
    @Schema(description = "区/县")
    private String district;
    @Schema(description = "详细地址")
    private String detail;
    @Schema(description = "是否默认：1 是 0 否")
    private Integer isDefault;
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
