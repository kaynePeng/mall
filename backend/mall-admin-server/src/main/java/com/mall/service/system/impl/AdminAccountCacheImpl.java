package com.mall.service.system.impl;

import com.mall.cache.RedisJsonCache;
import com.mall.entity.system.SysAdmin;
import com.mall.service.system.AdminAccountCache;
import com.mall.service.system.AdminAccountInfo;
import com.mall.service.system.AdminPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 账号资料缓存实现。回源只查 sys_admins + sys_admin_roles 两条，不碰菜单和权限码。
 */
@Service
@RequiredArgsConstructor
public class AdminAccountCacheImpl implements AdminAccountCache {

    private static final String KEY_PREFIX = "admin:acct:";

    /** 账号资料很稳定，失效靠主动 evict；TTL 只兜底手改库 */
    private static final Duration TTL = Duration.ofMinutes(30);

    private final RedisJsonCache cache;
    private final AdminPermissionService adminPermissionService;


    @Override
    public AdminAccountInfo get(Long adminId) {
        String key = KEY_PREFIX + adminId;
        // 单飞回源：账号被停用/删除时 requireAdmin 抛 UNAUTHORIZED，不写缓存
        return cache.getOrLoad(key, AdminAccountInfo.class, TTL, () -> {
            SysAdmin admin = adminPermissionService.requireAdmin(adminId);
            AdminAccountInfo info = new AdminAccountInfo();
            info.setAdminId(admin.getId());
            info.setUsername(admin.getUsername());
            info.setRealName(admin.getRealName());
            info.setRoleIds(adminPermissionService.roleIdsOf(adminId));
            return info;
        });
    }

    @Override
    public void evict(Long adminId) {
        cache.delete(KEY_PREFIX + adminId);
    }
}