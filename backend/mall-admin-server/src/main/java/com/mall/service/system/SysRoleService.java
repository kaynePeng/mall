package com.mall.service.system;

import com.mall.dto.system.SysRoleReq;
import com.mall.dto.system.SysRoleVO;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 角色与授权：角色维护、角色菜单覆盖式授权、菜单权限码汇总。
 */
public interface SysRoleService {

    List<SysRoleVO> list();

    List<SysRoleVO> listOptions();

    Long save(SysRoleReq req);

    void delete(Long id);

    List<Long> menuIdsOf(Long roleId);

    void saveMenus(Long roleId, List<Long> menuIds);

    Set<String> permissionsOf(Collection<Long> menuIds);
}
