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

@Data
@TableName("sys_menus")
public class SysMenu {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;

    @Schema(description = "父菜单 id，0 表示顶级")
    private Long parentId;

    @Schema(description = "菜单名称")
    private String title;

    @Schema(description = "路由地址，如 /goods")
    private String path;

    /** 组件路径（相对 src/views，如 Goods 或 system/role/index） */
    @Schema(description = "组件路径（相对 src/views 的 vue 路径），无则用 path 兜底")
    private String component;

    /** Element Plus 图标组件名 */
    @Schema(description = "侧栏图标名（Element Plus 图标组件名）")
    private String icon;

    /** 权限码，如 system:account；为空表示该菜单无需权限 */
    @Schema(description = "权限码，如 system:account；为空表示无需权限")
    private String perm;

    /** 是否显示在侧栏：1 显示 0 隐藏（隐藏页仍注册路由，如详情页） */
    @Schema(description = "是否显示在侧栏：1 显示 0 隐藏（隐藏页仍注册路由）")
    private Integer visible;

    @Schema(description = "排序，越小越靠前")
    private Integer sort;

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

