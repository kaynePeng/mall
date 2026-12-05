package com.mall.service.system;

import java.util.Collection;
import java.util.Map;

/**
 * 角色授权缓存：一个角色一份「菜单 + 权限码」，与谁挂了这个角色无关。
 * 重新授权、角色改名、菜单 perm 变化时失效，不需要让挂它的账号重算。
 */
public interface AdminRoleGrantCache {

    /** 按角色 id 批量取，一次 MGET；未命中的角色回源后写回 */
    Map<Long, AdminRoleGrant> getAll(Collection<Long> roleIds);

    void evict(Long roleId);

    /** 菜单变了会影响所有角色的权限码，需要整体失效 */
    void evictAll();
}