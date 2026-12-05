package com.mall.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "角色菜单授权（入参）")
public class SysRoleMenuReq {

    @Schema(description = "勾选的菜单 id 列表，空数组表示取消全部授权")
    private List<Long> menuIds;
}



