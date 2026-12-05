package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AdminMenuVO {

    @Schema(description = "主键")
    private Long id;

    @Schema(description = "父菜单 id，0 表示顶级")
    private Long parentId;

    @Schema(description = "菜单名称")
    private String title;

    @Schema(description = "路由地址")
    private String path;

    @Schema(description = "组件路径（相对 src/views）")
    private String component;

    @Schema(description = "侧栏图标名（Element Plus 组件名）")
    private String icon;

    @Schema(description = "排序，越小越靠前")
    private Integer sort;

    /** 权限码，如 system:account；为空表示无需权限 */
    @Schema(description = "权限码，为空表示无需权限")
    private String perm;

    /** 是否显示在侧栏：1 显示 0 隐藏 */
    @Schema(description = "是否显示在侧栏：1 显示 0 隐藏")
    private Integer visible;

    /** 状态：1 启用 0 停用（侧栏树只返回启用项，菜单管理树含停用项） */
    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;

    /** 子菜单，叶子为空数组 */
    private List<AdminMenuVO> children = new ArrayList<>();
}



