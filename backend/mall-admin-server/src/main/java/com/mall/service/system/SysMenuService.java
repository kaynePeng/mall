package com.mall.service.system;

import com.mall.dto.system.AdminMenuReq;
import com.mall.dto.system.AdminMenuVO;

import java.util.List;
import java.util.Set;

/**
 * 菜单维护：树查询（含停用）、新增/修改/删除，编码与路径唯一性在这里校验。
 */
public interface SysMenuService {

    /** 按已授权菜单过滤的树，给登录后的侧栏用。 */
    List<AdminMenuVO> tree(Set<Long> allowedIds);

    /** 不过滤的完整树（含停用），给菜单管理页用。 */
    List<AdminMenuVO> adminTree();

    Long save(AdminMenuReq req);

    void delete(Long id);
}
