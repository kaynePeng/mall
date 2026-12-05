package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "管理后台账号（出参）")
public class AdminAccountVO {

    @Schema(description = "主键")
    private Long id;

    @Schema(description = "登录名")
    private String username;

    @Schema(description = "姓名")
    private String realName;

    @Schema(description = "状态：1 正常 0 停用")
    private Integer status;

    @Schema(description = "角色 id 列表，空数组表示超级管理员")
    private List<Long> roleIds;

    @Schema(description = "创建时间 yyyy-MM-dd HH:mm:ss")
    private String createdAt;
}




