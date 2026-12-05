package com.mall.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {

    /**
     * 物理删除某角色的全部菜单授权。
     * 关系表不能用逻辑删除：uk_role_menu(role_id, menu_id) 不含 deleted，
     * 收回后再授权同一菜单会撞唯一键。
     */
    @Delete("DELETE FROM sys_role_menus WHERE role_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") Long roleId);
}