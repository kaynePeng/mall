package com.mall.service.system;

import lombok.Data;

import java.util.Set;

/**
 * 角色授权缓存（Redis）：一个角色能看哪些菜单、有哪些权限码。
 * 与「谁挂了这个角色」无关，所以给角色重新授权时只需清这一个键，不用动挂它的账号。
 */
@Data
public class AdminRoleGrant {

    private Long roleId;

    private String roleCode;

    /** 权限码，来自被授权菜单的 perm，已去空去重 */
    private Set<String> permissions;

    /** 可见菜单 id，已含祖先（避免勾了子菜单但父级缺失导致菜单树断层） */
    private Set<Long> menuIds;
}