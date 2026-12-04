package com.mall.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 管理端接口权限：value 是权限码（对应 sys_menus.perm），多个时任一命中即通过。
 * 标在方法上优先，标在类上对该类所有方法生效。超级管理员（无角色）恒通过。
 *
 * 漏配会被 AdminPermCoverageCheck 在启动时拦下——写管理端接口必须带这个注解或在白名单里。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePerm {

    /** 权限码，如 mall:goods；多个表示"任一" */
    String[] value();
}
