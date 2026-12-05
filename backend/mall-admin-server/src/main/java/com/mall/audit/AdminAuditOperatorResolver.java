package com.mall.audit;

import com.mall.security.AdminContext;
import com.mall.security.AdminUserContext;
import com.mall.service.system.AdminUserInfo;
import org.springframework.stereotype.Component;

/**
 * 管理后台的操作人：直接读 AdminUserContext（AdminPermInterceptor 已装配），不再自己查库。
 * 匿名（未登录）不记审计；上下文缺失时退回只记 id，不让审计把请求带崩。
 */
@Component
public class AdminAuditOperatorResolver implements AuditOperatorResolver {


    @Override
    public AuditOperator resolve() {
        Long adminId = AdminContext.get();
        if (adminId == null) {
            return null;
        }
        AdminUserInfo userInfo = AdminUserContext.get();
        if (userInfo == null) {
            return new AuditOperator(String.valueOf(adminId), null, "admin");
        }
        return new AuditOperator(userInfo.getUsername(), userInfo.getRealName(), "admin");
    }
}