package com.mall.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.SysAdminRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysAdminRoleMapper extends BaseMapper<SysAdminRole> {

    /**
     * 物理删除某账号的全部角色关系。
     * 关系表不能用逻辑删除：uk_admin_role(admin_id, role_id) 不含 deleted，
     * 逻辑删除后重新授权同一角色会撞唯一键。
     */
    @Delete("DELETE FROM sys_admin_roles WHERE admin_id = #{adminId}")
    int deleteByAdminId(@Param("adminId") Long adminId);
}