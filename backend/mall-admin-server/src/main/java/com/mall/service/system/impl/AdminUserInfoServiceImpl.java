package com.mall.service.system.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.security.AdminUserContext;
import com.mall.service.system.AdminAccountCache;
import com.mall.service.system.AdminAccountInfo;
import com.mall.service.system.AdminRoleGrant;
import com.mall.service.system.AdminRoleGrantCache;
import com.mall.service.system.AdminUserInfo;
import com.mall.service.system.AdminUserInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 用户信息装配：账号资料（admin:acct）+ 角色授权（admin:role）合并成一次请求的快照。
 * 命中时一次 Redis GET（角色只有 MGET 一次），不查库；账号被停用/删除会在回源时抛 UNAUTHORIZED。
 */
@Service
@RequiredArgsConstructor
public class AdminUserInfoServiceImpl implements AdminUserInfoService {

    private static final String SUPER_PERM = "*";
    private static final String SUPER_ROLE = "SUPER_ADMIN";

    /** 延迟双删的间隔：覆盖「提交前读到旧值、提交后才写回 Redis」的回填窗口 */
    private static final long DOUBLE_DELETE_DELAY_MS = 1000L;

    private static final ScheduledExecutorService DELAYED_EVICT = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "admin-cache-evict");
        t.setDaemon(true);
        return t;
    });

    private final AdminAccountCache accountCache;
    private final AdminRoleGrantCache roleGrantCache;


    @Override
    public AdminUserInfo get(Long adminId) {
        // 请求内已装配过就直接用，一次请求最多一次装配
        AdminUserInfo memo = AdminUserContext.get();
        if (memo != null && adminId.equals(memo.getAdminId())) {
            return memo;
        }
        AdminAccountInfo account = accountCache.get(adminId);
        if (account == null) {
            // 回源被限流或超时：拿不到账号就不能放行，按未登录处理
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        AdminUserInfo info = new AdminUserInfo();
        info.setAdminId(account.getAdminId());
        info.setUsername(account.getUsername());
        info.setRealName(account.getRealName());

        if (account.getRoleIds() == null || account.getRoleIds().isEmpty()) {
            // 一个角色都没挂 = 超级管理员，不受菜单限制
            info.setSuperAdmin(true);
            info.setPermissions(Set.of(SUPER_PERM));
            info.setRoleCodes(List.of(SUPER_ROLE));
            info.setMenuIds(null);
        } else {
            info.setSuperAdmin(false);
            fillFromRoles(info, account.getRoleIds());
        }
        AdminUserContext.set(info);
        return info;
    }

    /*
     * 三个 evict 都不清 AdminUserContext：上下文是「这次请求是谁」的快照，请求开始就定了，
     * 写操作只影响后续请求。清了反而会让同一次请求的审计拿不到操作人姓名。
     */

    @Override
    public void evictAccount(Long adminId) {
        evictSafely(() -> accountCache.evict(adminId));
    }

    @Override
    public void evictRole(Long roleId) {
        evictSafely(() -> roleGrantCache.evict(roleId));
    }

    @Override
    public void evictAllRoles() {
        evictSafely(() -> roleGrantCache.evictAll());
    }

    /**
     * 延迟双删：事务提交后删一次，1 秒后再删一次。
     * 第一次保证「接口返回后下一个请求必然重算」；第二次杀掉「提交前读到旧值、提交后才写回」的回填，
     * 把权限变更的最坏不一致时间从 TTL 全长（30 分钟）收敛到 1 秒。
     */
    private void evictSafely(Runnable evict) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // 事务内调用：提交前删键会被旧值回填，必须挪到提交之后
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    runAndReschedule(evict);
                }
            });
            return;
        }
        runAndReschedule(evict);
    }

    private void runAndReschedule(Runnable evict) {
        evict.run();
        DELAYED_EVICT.schedule(() -> {
            try {
                evict.run();
            } catch (Exception e) {
                // 补删失败就等 TTL 兜底，不影响主流程
            }
        }, DOUBLE_DELETE_DELAY_MS, TimeUnit.MILLISECONDS);
    }

    /** 多个角色的菜单取并集：每个角色的祖先已各自展开过，并集仍然包含全部祖先 */
    private void fillFromRoles(AdminUserInfo info, List<Long> roleIds) {
        Map<Long, AdminRoleGrant> grants = roleGrantCache.getAll(roleIds);
        Set<String> permissions = new LinkedHashSet<>();
        Set<Long> menuIds = new HashSet<>();
        List<String> roleCodes = new ArrayList<>(roleIds.size());
        for (Long roleId : roleIds) {
            AdminRoleGrant grant = grants.get(roleId);
            if (grant == null) {
                continue;
            }
            permissions.addAll(grant.getPermissions());
            menuIds.addAll(grant.getMenuIds());
            if (grant.getRoleCode() != null) {
                roleCodes.add(grant.getRoleCode());
            }
        }
        info.setPermissions(permissions);
        info.setMenuIds(menuIds);
        info.setRoleCodes(roleCodes);
    }
}