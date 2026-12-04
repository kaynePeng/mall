package com.mall.audit;

import com.mall.entity.SysAdmin;
import com.mall.mapper.SysAdminMapper;
import com.mall.security.AdminContext;
import org.springframework.stereotype.Component;

/**
 * 管理后台的操作人：AdminContext 里的 adminId 反查 sys_admins。匿名（未登录）不记审计。
 */
@Component
public class AdminAuditOperatorResolver implements AuditOperatorResolver {

    private final SysAdminMapper adminMapper;

    public AdminAuditOperatorResolver(SysAdminMapper adminMapper) {
        this.adminMapper = adminMapper;
    }

    @Override
    public AuditOperator resolve() {
        Long adminId = AdminContext.get();
        if (adminId == null) {
            return null;
        }
        SysAdmin admin = adminMapper.selectById(adminId);
        if (admin == null) {
            return new AuditOperator(String.valueOf(adminId), null, "admin");
        }
        return new AuditOperator(admin.getUsername(), admin.getRealName(), "admin");
    }
}
