package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "管理后台菜单（入参）")
public class AdminMenuReq {

    @Schema(description = "主键，编辑时由后端按路径回填")
    private Long id;

    @Schema(description = "父菜单 id，顶级传 0 或不传")
    private Long parentId;

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 32, message = "菜单名称最长 32 个字符")
    @Schema(description = "菜单名称（侧栏显示）")
    private String title;

    @Schema(description = "路由地址，如 /system/adminAccount")
    private String path;

    @Schema(description = "组件路径（相对 src/views），如 system/adminAccount/index；父级分组菜单可留空")
    private String component;

    @Schema(description = "Element Plus 图标组件名，如 User")
    private String icon;

    @Schema(description = "权限码，如 system:account；为空表示无需权限")
    private String perm;

    /** 是否显示在侧栏：1 显示 0 隐藏；不传默认显示 */
    @Schema(description = "是否显示在侧栏：1 显示 0 隐藏")
    private Integer visible;

    @Schema(description = "排序号，升序")
    private Integer sort;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}




