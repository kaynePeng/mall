package com.mall.service.system.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.system.SysRoleReq;
import com.mall.dto.system.SysRoleVO;
import com.mall.entity.system.SysRole;
import com.mall.entity.system.SysRoleMenu;
import com.mall.entity.system.SysMenu;
import com.mall.mapper.system.SysMenuMapper;
import com.mall.mapper.system.SysRoleMapper;
import com.mall.mapper.system.SysRoleMenuMapper;
import com.mall.service.system.AdminUserInfoService;
import com.mall.service.system.SysRoleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理后台角色与「角色→菜单」授权。权限码由被授权菜单的 perm 汇总得到，不单独维护权限表。
 */
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl implements SysRoleService {

    private final SysRoleMapper adminRoleMapper;
    private final SysRoleMenuMapper adminRoleMenuMapper;
    private final SysMenuMapper adminMenuMapper;
    private final AdminUserInfoService adminUserInfoService;


    public List<SysRoleVO> list() {
        return adminRoleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId))
                .stream().map(this::toVO).toList();
    }

    public List<SysRoleVO> listOptions() {
        return adminRoleMapper.selectList(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getStatus, 1)
                        .orderByAsc(SysRole::getId))
                .stream().map(this::toVO).toList();
    }

    public Long save(SysRoleReq req) {
        if (adminRoleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, req.getRoleCode())
                .ne(req.getId() != null, SysRole::getId, req.getId())) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "角色编码已存在");
        }
        SysRole role = req.getId() == null ? new SysRole() : requireRole(req.getId());
        role.setRoleCode(req.getRoleCode());
        role.setRoleName(req.getRoleName());
        role.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        role.setRemark(req.getRemark());
        if (req.getId() == null) {
            adminRoleMapper.insert(role);
        } else {
            adminRoleMapper.updateById(role);
        }
        // 只清这个角色的授权缓存；挂它的账号下次请求自然读到新权限，不用重算账号资料
        adminUserInfoService.evictRole(role.getId());
        return role.getId();
    }

    @Transactional
    public void delete(Long id) {
        requireRole(id);
        // 角色删除时连带清掉授权关系，避免留下孤儿授权（关系表物理删除，唯一键不含 deleted）
        adminRoleMapper.deleteById(id);
        adminRoleMenuMapper.deleteByRoleId(id);
        adminUserInfoService.evictRole(id);
    }

    /** 角色已授权的菜单 id（含父级，前端树回显用） */
    public List<Long> menuIdsOf(Long roleId) {
        return adminRoleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream().map(SysRoleMenu::getMenuId).distinct().sorted().toList();
    }

    /** 覆盖式保存角色菜单：先清旧授权再写新授权 */
    @Transactional
    public void saveMenus(Long roleId, List<Long> menuIds) {
        requireRole(roleId);
        // 关系表必须物理删除，逻辑删除会撞 uk_role_menu（唯一键不含 deleted）
        adminRoleMenuMapper.deleteByRoleId(roleId);
        // 先清缓存再写新授权：清空授权的分支也会走到，不能只在方法末尾清
        adminUserInfoService.evictRole(roleId);
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        // 只接受库里真实存在的菜单 id
        Set<Long> validIds = adminMenuMapper.selectBatchIds(menuIds).stream()
                .map(SysMenu::getId).collect(Collectors.toSet());
        for (Long menuId : new LinkedHashSet<>(menuIds)) {
            if (!validIds.contains(menuId)) {
                continue;
            }
            SysRoleMenu grant = new SysRoleMenu();
            grant.setRoleId(roleId);
            grant.setMenuId(menuId);
            adminRoleMenuMapper.insert(grant);
        }
    }

    /** 角色对应菜单的权限码集合（去空、去重）；角色为空表示超级管理员，由调用方给 "*" */
    public Set<String> permissionsOf(Collection<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return Set.of();
        }
        List<SysMenu> menus = adminMenuMapper.selectBatchIds(menuIds);
        return menus.stream().map(SysMenu::getPerm)
                .filter(p -> p != null && !p.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private SysRole requireRole(Long id) {
        SysRole role = id == null ? null : adminRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "角色不存在");
        }
        return role;
    }

    private SysRoleVO toVO(SysRole role) {
        SysRoleVO vo = new SysRoleVO();
        vo.setId(role.getId());
        vo.setRoleCode(role.getRoleCode());
        vo.setRoleName(role.getRoleName());
        vo.setStatus(role.getStatus());
        vo.setRemark(role.getRemark());
        vo.setMenuIds(menuIdsOf(role.getId()));
        return vo;
    }
}



