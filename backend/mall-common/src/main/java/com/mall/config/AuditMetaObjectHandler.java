package com.mall.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.mall.security.AdminContext;
import com.mall.security.UserContext;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 公共审计字段自动填充（AGENTS.md §2 公共审计字段）：
 * 插入填 create_time / update_time / created_by / updated_by；
 * 更新填 update_time / updated_by。
 * 创建人统一取当前登录用户 id（商城无工号体系，用 id 字符串落库）。
 */
@Component
public class AuditMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        String userId = currentUserId();
        fillIfAbsent(metaObject, "createTime", now);
        fillIfAbsent(metaObject, "updateTime", now);
        fillIfAbsent(metaObject, "createdBy", userId);
        fillIfAbsent(metaObject, "updatedBy", userId);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.hasSetter("updateTime")) {
            setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
        }
        String userId = currentUserId();
        if (userId != null && metaObject.hasSetter("updatedBy")) {
            setFieldValByName("updatedBy", userId, metaObject);
        }
    }

    private String currentUserId() {
        // 后台操作走管理员身份，前缀 admin: 便于和 C 端用户 id 区分
        Long adminId = AdminContext.get();
        if (adminId != null) {
            return "admin:" + adminId;
        }
        Long id = UserContext.get();
        return id == null ? null : String.valueOf(id);
    }

    private void fillIfAbsent(MetaObject metaObject, String field, Object value) {
        if (value != null && metaObject.hasSetter(field) && metaObject.getValue(field) == null) {
            setFieldValByName(field, value, metaObject);
        }
    }
}


