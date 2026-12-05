package com.mall.service.system.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.entity.system.SysAdmin;
import com.mall.entity.system.SysAdminRole;
import com.mall.entity.system.SysMenu;
import com.mall.entity.system.SysRole;
import com.mall.entity.system.SysRoleMenu;
import com.mall.mapper.system.SysAdminMapper;
import com.mall.mapper.system.SysAdminRoleMapper;
import com.mall.mapper.system.SysMenuMapper;
import com.mall.mapper.system.SysRoleMapper;
import com.mall.mapper.system.SysRoleMenuMapper;
import com.mall.service.system.AdminPermissionService;
import com.mall.service.system.AdminRoleGrant;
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
@RequiredArgsConstructor
public class AdminPermissionServiceImpl implements AdminPermissionService {

    private final SysAdminMapper sysAdminMapper;
    private final SysAdminRoleMapper sysAdminRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysMenuMapper sysMenuMapper;


    @Override
    public SysAdmin requireAdmin(Long adminId) {
        SysAdmin admin = adminId == null ? null : sysAdminMapper.selectById(adminId);
        if (admin == null || admin.getStatus() == null || admin.getStatus() != 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "登录状态已失效");
        }
        return admin;
    }

    @Override
    public List<Long> roleIdsOf(Long adminId) {
        return sysAdminRoleMapper.selectList(Wrappers.<SysAdminRole>lambdaQuery()
                        .eq(SysAdminRole::getAdminId, adminId))
                .stream().map(SysAdminRole::getRoleId).distinct().toList();
    }

    @Override
    public List<String> roleCodes(Long adminId) {
        List<Long> roleIds = roleIdsOf(adminId);
        if (roleIds.isEmpty()) {
            return List.of("SUPER_ADMIN");
        }
        return sysRoleMapper.selectBatchIds(roleIds).stream().map(SysRole::getRoleCode).toList();
    }

    @Override
    public AdminRoleGrant loadRoleGrant(Long roleId) {
        SysRole role = roleId == null ? null : sysRoleMapper.selectById(roleId);
        if (role == null) {
            return null;
        }
        Set<Long> granted = sysRoleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
        Set<Long> menuIds = withAncestors(granted);

        AdminRoleGrant grant = new AdminRoleGrant();
        grant.setRoleId(roleId);
        grant.setRoleCode(role.getRoleCode());
        grant.setMenuIds(menuIds);
        grant.setPermissions(permsOf(menuIds));
        return grant;
    }

    /** 勾了子菜单但没勾父级时，父级也要出现，否则菜单树断层 */
    private Set<Long> withAncestors(Set<Long> granted) {
        if (granted.isEmpty()) {
            return Set.of();
        }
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

    private Set<String> permsOf(Set<Long> menuIds) {
        if (menuIds.isEmpty()) {
            return Set.of();
        }
        return sysMenuMapper.selectBatchIds(menuIds).stream()
                .map(SysMenu::getPerm)
                .filter(p -> p != null && !p.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}