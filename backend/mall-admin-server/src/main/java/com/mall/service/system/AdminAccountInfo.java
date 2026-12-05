package com.mall.service.system;

import lombok.Data;

import java.util.List;

/**
 * 账号资料缓存（Redis），只放 sys_admins 的字段和它挂的角色 id。
 * 权限码、菜单都不在这里——那些取决于角色，见 {@link AdminRoleGrant}，改角色时不需要让所有人的资料失效。
 */
@Data
public class AdminAccountInfo {

    private Long adminId;

    private String username;

    private String realName;

    /** 挂的角色 id；空表示超级管理员 */
    private List<Long> roleIds;
}