package com.mall.service.system;

import lombok.Data;

import java.util.List;
import java.util.Set;

/**
 * 管理端用户信息：一次认证解析的完整结果，缓存在 Redis 跨请求复用。
 * 注意里面不只有账号资料（username / realName），还有授权结果（权限码、角色编码、可见菜单），
 * 所以改角色授权、改菜单 perm 都要清它，不只是改昵称才清。
 * 只作为缓存的值，不是接口出入参——对外的用户信息是 {@link com.mall.dto.system.AdminProfileVO}。
 */
@Data
public class AdminUserInfo {

    private Long adminId;

    private String username;

    private String realName;

    /** 是否超级管理员（库里没挂任何角色） */
    private boolean superAdmin;

    /** 权限码；超级管理员为 ["*"] */
    private Set<String> permissions;

    /** 角色编码；超级管理员为 ["SUPER_ADMIN"] */
    private List<String> roleCodes;

    /** 可见菜单 id；null 表示不限（超级管理员） */
    private Set<Long> menuIds;
}