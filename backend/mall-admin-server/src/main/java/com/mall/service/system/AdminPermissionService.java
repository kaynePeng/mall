package com.mall.service.system;

import com.mall.entity.system.SysAdmin;

import java.util.List;

/**
 * 管理端权限的数据库解析层：账号、角色、授权关系只在这里读，缓存层不直接碰 mapper。
 * 账号无角色视为超级管理员（权限码为 *，菜单不限）。
 */
public interface AdminPermissionService {

    /** 取账号，不存在或已停用抛 UNAUTHORIZED */
    SysAdmin requireAdmin(Long adminId);

    /** 账号挂的角色 id；为空即超级管理员 */
    List<Long> roleIdsOf(Long adminId);

    /** 角色编码列表；超级管理员返回 SUPER_ADMIN（登录日志用） */
    List<String> roleCodes(Long adminId);

    /**
     * 单个角色的授权快照：菜单 id（含祖先）+ 权限码 + 角色编码。
     * 角色不存在返回 null，由调用方按「无授权」处理。
     */
    AdminRoleGrant loadRoleGrant(Long roleId);
}