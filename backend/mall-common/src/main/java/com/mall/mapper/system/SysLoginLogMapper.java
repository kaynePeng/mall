package com.mall.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.common.KeyCountVO;
import com.mall.entity.system.SysLoginLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 登录日志：看板统计用 6 条聚合查询，复杂 SQL 统一放在
 * resources/mapper/system/SysLoginLogMapper.xml（按域分目录，与接口包一一对应）。
 * platform 传 null 表示两端合计。
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLog> {

    List<KeyCountVO> countByDay(@Param("start") LocalDateTime start, @Param("result") String result,
                                @Param("platform") String platform);

    List<KeyCountVO> countByHour(@Param("start") LocalDateTime start, @Param("platform") String platform);

    long countDistinctUsers(@Param("start") LocalDateTime start, @Param("platform") String platform);

    List<KeyCountVO> countTopUsers(@Param("start") LocalDateTime start, @Param("limit") int limit,
                                   @Param("platform") String platform);

    List<KeyCountVO> countTopLocations(@Param("start") LocalDateTime start, @Param("limit") int limit,
                                       @Param("platform") String platform);

    List<KeyCountVO> countFailReasons(@Param("start") LocalDateTime start, @Param("limit") int limit,
                                      @Param("platform") String platform);
}