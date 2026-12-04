package com.mall.audit;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 审计模块名：URI 首段映射到中文名，管理后台与 C 端共用一张表。
 * 新增模块时在这里补一条（拿不准就返回原 segment，至少不会写错）。
 */
@Component
public class AuditMeta {

    private static final Map<String, String> MODULES = Map.ofEntries(
            // 管理后台
            Map.entry("goods", "商品管理"),
            Map.entry("category", "分类管理"),
            Map.entry("banner", "首页轮播"),
            Map.entry("upload", "素材上传"),
            Map.entry("accounts", "管理员账号"),
            Map.entry("roles", "角色权限"),
            Map.entry("menus", "菜单管理"),
            Map.entry("audits", "操作审计"),
            Map.entry("login-logs", "登录日志"),
            // C 端（小程序 / H5）
            Map.entry("cart", "购物车"),
            Map.entry("orders", "订单"),
            Map.entry("pay", "支付"),
            Map.entry("user", "用户中心"),
            Map.entry("users", "用户中心")
    );

    public String module(String uri) {
        String p = uri.replaceFirst("^/api/admin/?", "").replaceFirst("^/api/?", "");
        String[] segs = p.split("/");
        String seg = segs.length == 0 ? "" : segs[0];
        return MODULES.getOrDefault(seg, seg);
    }

    /** 操作类型不按方法猜业务动作（查询也可能用 POST），直接记 HTTP 方法 */
    public String action(String method) {
        return method == null ? "" : method.toUpperCase();
    }
}
