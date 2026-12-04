package com.mall.service.system.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.entity.SysAdmin;
import com.mall.entity.SysAdminRole;
import com.mall.entity.SysMenu;
import com.mall.entity.SysRole;
import com.mall.entity.SysRoleMenu;
import com.mall.mapper.SysAdminMapper;
import com.mall.mapper.SysAdminRoleMapper;
import com.mall.mapper.SysMenuMapper;
import com.mall.mapper.SysRoleMapper;
import com.mall.mapper.SysRoleMenuMapper;
import com.mall.service.system.AdminPermissionService;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理员权限解析：账号 → 角色（sys_admin_roles，可多个）→ 菜单（sys_role_menus）→ 权限码（sys_menus.perm）。
 * 一个角色都没挂的账号视为超级管理员，拥有全部菜单与权限码 "*"。
 */
@Service
public class AdminPermissionServiceImpl implements AdminPermissionService {

    private final SysAdminMapper sysAdminMapper;
    private final SysAdminRoleMapper sysAdminRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysMenuMapper sysMenuMapper;

    public AdminPermissionServiceImpl(SysAdminMapper sysAdminMapper, SysAdminRoleMapper sysAdminRoleMapper,
                                  SysRoleMapper sysRoleMapper, SysRoleMenuMapper sysRoleMenuMapper,
                                  SysMenuMapper sysMenuMapper) {
        this.sysAdminMapper = sysAdminMapper;
        this.sysAdminRoleMapper = sysAdminRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysMenuMapper = sysMenuMapper;
    }

    public SysAdmin requireAdmin(Long adminId) {
        SysAdmin admin = adminId == null ? null : sysAdminMapper.selectById(adminId);
        if (admin == null || admin.getStatus() == null || admin.getStatus() != 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "登录状态已失效");
        }
        return admin;
    }

    /** 账号挂的角色 id；为空即超级管理员 */
    public List<Long> roleIdsOf(Long adminId) {
        return sysAdminRoleMapper.selectList(Wrappers.<SysAdminRole>lambdaQuery()
                        .eq(SysAdminRole::getAdminId, adminId))
                .stream().map(SysAdminRole::getRoleId).distinct().toList();
    }

    public boolean isSuperAdmin(Long adminId) {
        return roleIdsOf(adminId).isEmpty();
    }

    /** 可见菜单 id 集合；超级管理员返回 null 表示不限 */
    public Set<Long> allowedMenuIds(Long adminId) {
        List<Long> roleIds = roleIdsOf(adminId);
        if (roleIds.isEmpty()) {
            return null;
        }
        Set<Long> granted = sysRoleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                        .in(SysRoleMenu::getRoleId, roleIds))
                .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
        if (granted.isEmpty()) {
            return Set.of();
        }
        // 勾了子菜单但没勾父级时，父级也要出现，否则菜单树断层
        Map<Long, Long> parentOf = sysMenuMapper.selectList(Wrappers.<SysMenu>lambdaQuery())
                .stream().collect(Collectors.toMap(SysMenu::getId,
                        m -> m.getParentId() == null ? 0L : m.getParentId()));
        Set<Long> withAncestors = new HashSet<>(granted);
        for (Long id : granted) {
            Long p = parentOf.get(id);
            while (p != null && p != 0L && withAncestors.add(p)) {
                p = parentOf.get(p);
            }
        }
        return withAncestors;
    }

    /** 权限码集合；超级管理员返回 ["*"] */
    public Set<String> permissions(Long adminId) {
        Set<Long> menuIds = allowedMenuIds(adminId);
        if (menuIds == null) {
            return Set.of("*");
        }
        if (menuIds.isEmpty()) {
            return Set.of();
        }
        return sysMenuMapper.selectBatchIds(menuIds).stream()
                .map(SysMenu::getPerm)
                .filter(p -> p != null && !p.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 角色编码列表；超级管理员返回 SUPER_ADMIN */
    public List<String> roleCodes(Long adminId) {
        List<Long> roleIds = roleIdsOf(adminId);
        if (roleIds.isEmpty()) {
            return List.of("SUPER_ADMIN");
        }
        return sysRoleMapper.selectBatchIds(roleIds).stream().map(SysRole::getRoleCode).toList();
    }
}
