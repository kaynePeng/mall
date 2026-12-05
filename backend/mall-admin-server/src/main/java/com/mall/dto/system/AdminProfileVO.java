package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class AdminProfileVO {

    @Schema(description = "登录账号")
    private String username;

    @Schema(description = "显示名")
    private String realName;

    /** 管理端只有一个超管角色，前端据此放行所有菜单 */
    private Boolean admin = true;

    private List<String> permissions = List.of("*");

    private List<String> roles = List.of("ADMIN");
}

