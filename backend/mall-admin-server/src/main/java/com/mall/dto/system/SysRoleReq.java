package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "管理后台角色（入参）")
public class SysRoleReq {

    @Schema(description = "主键，编辑时由后端按路径回填")
    private Long id;

    @NotBlank(message = "角色编码不能为空")
    @Size(max = 64, message = "角色编码最长 64 个字符")
    @Schema(description = "角色编码，唯一，如 STORE_OPERATOR")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 64, message = "角色名称最长 64 个字符")
    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;

    @Size(max = 255, message = "备注最长 255 个字符")
    @Schema(description = "备注")
    private String remark;
}



