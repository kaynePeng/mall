package com.mall.audit;

/**
 * 各端自己实现：管理后台从 AdminContext + sys_admins 取，C 端从 UserContext + users 取。
 * 返回 null 表示当前请求是匿名，不记审计。
 */
public interface AuditOperatorResolver {

    AuditOperator resolve();
}
