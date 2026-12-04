package com.mall.audit;

/**
 * 审计操作人：no 登录名/openid，name 显示名，platform 端（admin / mall）。
 */
public record AuditOperator(String no, String name, String platform) {
}
