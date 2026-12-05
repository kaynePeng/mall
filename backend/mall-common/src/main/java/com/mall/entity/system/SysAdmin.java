package com.mall.entity.system;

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
 * 管理后台账号（对应 sys_admins）。与 C 端 users 完全隔离，授权边界不同；
 * 角色关系走 sys_admin_roles（多角色），本表不存角色字段。
 */
@Data
@TableName("sys_admins")
public class SysAdmin {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;
    @Schema(description = "登录账号")
    private String username;
    /** pbkdf2 摘要，格式：迭代次数$盐(base64)$摘要(base64) */
    @Schema(description = "口令摘要：pbkdf2 迭代次数$盐$摘要，base64")
    private String password;
    @Schema(description = "显示名")
    private String realName;
    /** 1 正常 0 停用 */
    @Schema(description = "状态：1 正常 0 停用")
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
