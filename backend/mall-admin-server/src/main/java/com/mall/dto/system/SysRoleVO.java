package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "管理后台角色（出参）")
public class SysRoleVO {

    @Schema(description = "主键")
    private Long id;

    @Schema(description = "角色编码")
    private String roleCode;

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "已授权菜单 id 列表")
    private List<Long> menuIds;
}



