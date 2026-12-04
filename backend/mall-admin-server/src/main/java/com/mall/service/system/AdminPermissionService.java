package com.mall.service.system;

import com.mall.entity.SysAdmin;

import java.util.List;
import java.util.Set;

/**
 * 管理端权限：账号无角色视为超级管理员（权限码为 *，恒通过），有角色时菜单取授权并集。
 * 权限码每请求由 AdminPermInterceptor 解析一次并缓存在 AdminContext，同一请求内不再查库。
 */
public interface AdminPermissionService {

    SysAdmin requireAdmin(Long adminId);

    List<Long> roleIdsOf(Long adminId);

    boolean isSuperAdmin(Long adminId);

    Set<Long> allowedMenuIds(Long adminId);

    Set<String> permissions(Long adminId);

    List<String> roleCodes(Long adminId);
}
