package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "管理后台账号（入参）：新增时 password 必填，编辑时留空表示不改口令")
public class AdminAccountReq {

    @Schema(description = "主键，编辑时由后端按路径回填")
    private Long id;

    @NotBlank(message = "登录名不能为空")
    @Size(max = 32, message = "登录名最长 32 个字符")
    @Pattern(regexp = "^[A-Za-z0-9_.-]+$", message = "登录名只能包含字母、数字、下划线、点、短横线")
    @Schema(description = "登录名")
    private String username;

    @Size(max = 32, message = "姓名最长 32 个字符")
    @Schema(description = "姓名")
    private String realName;

    @Schema(description = "明文口令：新增必填，编辑留空表示不修改；仅用于入库前加盐摘要，不回传")
    private String password;

    @Schema(description = "状态：1 正常 0 停用")
    private Integer status;

    @Schema(description = "角色 id 列表；不传表示不改，空数组表示设为超级管理员")
    private List<Long> roleIds;
}




