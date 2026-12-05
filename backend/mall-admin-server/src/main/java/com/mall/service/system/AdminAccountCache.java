package com.mall.service.system;

/**
 * 账号资料缓存：sys_admins 一行 + 它挂的角色 id，按 adminId 缓存。
 * 只由账号维护接口失效；角色授权变化不影响它。
 */
public interface AdminAccountCache {

    /** 取账号资料；账号不存在或已停用抛 UNAUTHORIZED */
    AdminAccountInfo get(Long adminId);

    void evict(Long adminId);
}