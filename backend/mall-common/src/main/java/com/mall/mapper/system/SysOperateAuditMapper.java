package com.mall.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.system.SysOperateAudit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysOperateAuditMapper extends BaseMapper<SysOperateAudit> {

    /** 批量插入（一条 multi-row 语句），供审计异步写库使用 */
    int insertBatch(@Param("list") List<SysOperateAudit> list);
}