package com.mall.service.system.impl;

import com.mall.cache.RedisJsonCache;
import com.mall.service.system.AdminPermissionService;
import com.mall.service.system.AdminRoleGrant;
import com.mall.service.system.AdminRoleGrantCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 角色授权缓存实现。角色数量远少于账号数量，所以失效范围天然小。
 */
@Service
@RequiredArgsConstructor
public class AdminRoleGrantCacheImpl implements AdminRoleGrantCache {

    private static final String KEY_PREFIX = "admin:role:";

    private static final Duration TTL = Duration.ofMinutes(30);

    private final RedisJsonCache cache;
    private final AdminPermissionService adminPermissionService;


    @Override
    public Map<Long, AdminRoleGrant> getAll(Collection<Long> roleIds) {
        Map<Long, AdminRoleGrant> result = new LinkedHashMap<>();
        if (roleIds == null || roleIds.isEmpty()) {
            return result;
        }
        List<Long> ids = roleIds.stream().distinct().toList();
        List<String> keys = ids.stream().map(id -> KEY_PREFIX + id).toList();
        List<AdminRoleGrant> cached = cache.getAll(keys, AdminRoleGrant.class);
        for (int i = 0; i < ids.size(); i++) {
            Long roleId = ids.get(i);
            AdminRoleGrant grant = cached.get(i);
            if (grant == null) {
                // 单飞回源：同一个角色被上万人共享时，只有一个线程真正查库
                grant = cache.getOrLoad(keys.get(i), AdminRoleGrant.class, TTL, () -> {
                    AdminRoleGrant loaded = adminPermissionService.loadRoleGrant(roleId);
                    // 角色已被删除但仍挂在账号上：按无授权处理，同时缓存空值避免每次都查库
                    return loaded != null ? loaded : emptyGrant(roleId);
                });
                if (grant == null) {
                    // 回源被限流/超时：本次按无授权处理（fail-closed），不拿旧权限放行
                    grant = emptyGrant(roleId);
                }
            }
            result.put(roleId, grant);
        }
        return result;
    }

    @Override
    public void evict(Long roleId) {
        cache.delete(KEY_PREFIX + roleId);
    }

    @Override
    public void evictAll() {
        cache.deleteByPrefix(KEY_PREFIX);
    }

    private AdminRoleGrant emptyGrant(Long roleId) {
        AdminRoleGrant grant = new AdminRoleGrant();
        grant.setRoleId(roleId);
        grant.setPermissions(Set.of());
        grant.setMenuIds(Set.of());
        return grant;
    }
}