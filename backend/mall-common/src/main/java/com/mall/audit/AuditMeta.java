package com.mall.audit;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;

/**
 * 审计模块名：直接取 controller 上的 {@code @Tag}（接口文档本来就要求写中文名），
 * 不再维护第二份 URI→中文 的字典；拿不到时才退回 URI 首段，至少不会写错。
 */
@Component
public class AuditMeta {

    /** 平台字段已经区分 admin / mall，模块名不必再带这段前缀 */
    private static final String ADMIN_PREFIX = "管理后台-";

    public String module(HandlerMethod handler, String uri) {
        if (handler != null) {
            Tag tag = handler.getBeanType().getAnnotation(Tag.class);
            if (tag != null && !tag.name().isBlank()) {
                String name = tag.name();
                return name.startsWith(ADMIN_PREFIX) ? name.substring(ADMIN_PREFIX.length()) : name;
            }
        }
        String p = uri.replaceFirst("^/api/admin/?", "").replaceFirst("^/api/?", "");
        String[] segs = p.split("/");
        return segs.length == 0 ? "" : segs[0];
    }

    /** 操作类型不按方法猜业务动作（查询也可能用 POST），直接记 HTTP 方法 */
    public String action(String method) {
        return method == null ? "" : method.toUpperCase();
    }
}