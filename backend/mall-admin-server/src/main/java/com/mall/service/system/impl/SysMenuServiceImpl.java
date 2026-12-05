package com.mall.service.system.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.system.AdminMenuReq;
import com.mall.dto.system.AdminMenuVO;
import com.mall.entity.system.SysMenu;
import com.mall.mapper.system.SysMenuMapper;
import com.mall.service.system.AdminUserInfoService;
import com.mall.service.system.SysMenuService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理后台菜单：读库返回树，前端据此注册动态路由和侧栏。
 * 权限码存 sys_menus.perm，侧栏树由角色授权过滤（见 AdminPermissionService）。
 */
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl implements SysMenuService {

    private final SysMenuMapper adminMenuMapper;
    private final AdminUserInfoService adminUserInfoService;


    /** 侧栏/路由用的树：只要启用项；allowedIds 为 null 表示不限（超级管理员） */
    public List<AdminMenuVO> tree(Set<Long> allowedIds) {
        return buildTree(true, allowedIds);
    }

    /** 菜单管理页用的树：含停用项 */
    public List<AdminMenuVO> adminTree() {
        return buildTree(false, null);
    }

    public Long save(AdminMenuReq req) {
        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        if (req.getId() != null && req.getId().equals(parentId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "父菜单不能是自己");
        }
        if (parentId != 0L && adminMenuMapper.selectById(parentId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "父菜单不存在");
        }
        String path = trimToNull(req.getPath());
        if (path != null) {
            long dup = adminMenuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery()
                    .eq(SysMenu::getPath, path)
                    .ne(req.getId() != null, SysMenu::getId, req.getId()));
            if (dup > 0) {
                throw new BusinessException(ErrorCode.CONFLICT, "路由地址已被其它菜单占用");
            }
        }
        SysMenu menu = req.getId() == null ? new SysMenu() : requireMenu(req.getId());
        menu.setParentId(parentId);
        menu.setTitle(req.getTitle());
        menu.setPath(path);
        menu.setComponent(trimToNull(req.getComponent()));
        menu.setIcon(trimToNull(req.getIcon()));
        menu.setPerm(trimToNull(req.getPerm()));
        menu.setVisible(req.getVisible() == null ? 1 : req.getVisible());
        menu.setSort(req.getSort() == null ? 0 : req.getSort());
        menu.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (req.getId() == null) {
            adminMenuMapper.insert(menu);
        } else {
            adminMenuMapper.updateById(menu);
        }
        // 菜单的 perm/父子关系变了，权限码与可见菜单都得重算
        adminUserInfoService.evictAllRoles();
        return menu.getId();
    }

    public void delete(Long id) {
        requireMenu(id);
        if (adminMenuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getParentId, id)) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "请先删除子菜单");
        }
        adminMenuMapper.deleteById(id);
        adminUserInfoService.evictAllRoles();
    }

    private List<AdminMenuVO> buildTree(boolean enabledOnly, Set<Long> allowedIds) {
        List<SysMenu> menus = adminMenuMapper.selectList(enabledOnly
                ? Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getStatus, 1)
                : Wrappers.<SysMenu>lambdaQuery());
        if (allowedIds != null) {
            menus = menus.stream().filter(m -> allowedIds.contains(m.getId())).toList();
        }
        Map<Long, List<SysMenu>> byParent = menus.stream()
                .collect(Collectors.groupingBy(SysMenu::getParentId));
        return build(0L, byParent);
    }

    private SysMenu requireMenu(Long id) {
        SysMenu menu = id == null ? null : adminMenuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "菜单不存在");
        }
        return menu;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private List<AdminMenuVO> build(Long parentId, Map<Long, List<SysMenu>> byParent) {
        List<SysMenu> list = byParent.getOrDefault(parentId, List.of());
        List<AdminMenuVO> result = new ArrayList<>(list.size());
        list.stream()
                .sorted(Comparator.comparing(SysMenu::getSort).thenComparing(SysMenu::getId))
                .forEach(m -> {
                    AdminMenuVO vo = new AdminMenuVO();
                    vo.setId(m.getId());
                    vo.setParentId(m.getParentId());
                    vo.setTitle(m.getTitle());
                    vo.setPath(m.getPath());
                    vo.setComponent(m.getComponent());
                    vo.setIcon(m.getIcon());
                    vo.setPerm(m.getPerm());
                    vo.setVisible(m.getVisible());
                    vo.setSort(m.getSort());
                    vo.setStatus(m.getStatus());
                    vo.setChildren(build(m.getId(), byParent));
                    result.add(vo);
                });
        return result;
    }
}





