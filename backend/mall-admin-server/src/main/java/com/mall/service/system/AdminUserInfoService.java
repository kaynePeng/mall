package com.mall.service.system;

/**
 * 管理端用户信息：把「账号资料」和「角色授权」两路缓存合并成一次请求的快照，放进 AdminUserContext。
 * 两路缓存各管各的失效，这里只做合并，不持有数据。
 */
public interface AdminUserInfoService {

    /** 取快照；账号不存在或已停用抛 UNAUTHORIZED。失败时用，不用再注入本服务 */
    AdminUserInfo get(Long adminId);

    /** 账号资料变了（改昵称、改状态、改绑角色、删账号） */
    void evictAccount(Long adminId);

    /** 某个角色的授权或编码变了（重新授权、角色改名） */
    void evictRole(Long roleId);

    /** 菜单变了，所有角色的权限码都要重算 */
    void evictAllRoles();
}