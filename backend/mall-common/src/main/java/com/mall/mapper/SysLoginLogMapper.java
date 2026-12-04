package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.common.KeyCountVO;
import com.mall.entity.SysLoginLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 登录日志：看板统计用 6 条聚合查询（与 ems 的 LoginLogMapper.xml 等价，这里用注解 SQL 不另建 XML）。
 * platform 传 null 表示两端合计。
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLog> {

    @Select("SELECT DATE_FORMAT(login_time, '%m-%d') AS k, COUNT(*) AS v FROM sys_login_logs "
            + "WHERE login_time >= #{start} AND result = #{result} "
            + "AND (#{platform} IS NULL OR platform = #{platform}) GROUP BY k ORDER BY k")
    List<KeyCountVO> countByDay(@Param("start") LocalDateTime start, @Param("result") String result,
                               @Param("platform") String platform);

    @Select("SELECT DATE_FORMAT(login_time, '%H') AS k, COUNT(*) AS v FROM sys_login_logs "
            + "WHERE login_time >= #{start} AND (#{platform} IS NULL OR platform = #{platform}) "
            + "GROUP BY k ORDER BY k")
    List<KeyCountVO> countByHour(@Param("start") LocalDateTime start, @Param("platform") String platform);

    @Select("SELECT COUNT(DISTINCT username) FROM sys_login_logs WHERE login_time >= #{start} "
            + "AND result = '成功' AND (#{platform} IS NULL OR platform = #{platform})")
    long countDistinctUsers(@Param("start") LocalDateTime start, @Param("platform") String platform);

    @Select("SELECT IFNULL(NULLIF(real_name, ''), username) AS k, COUNT(*) AS v FROM sys_login_logs "
            + "WHERE login_time >= #{start} AND result = '成功' AND username IS NOT NULL "
            + "AND (#{platform} IS NULL OR platform = #{platform}) GROUP BY k ORDER BY v DESC LIMIT #{limit}")
    List<KeyCountVO> countTopUsers(@Param("start") LocalDateTime start, @Param("limit") int limit,
                                   @Param("platform") String platform);

    @Select("SELECT IFNULL(NULLIF(location, ''), '未知') AS k, COUNT(*) AS v FROM sys_login_logs "
            + "WHERE login_time >= #{start} AND result = '成功' "
            + "AND (#{platform} IS NULL OR platform = #{platform}) GROUP BY k ORDER BY v DESC LIMIT #{limit}")
    List<KeyCountVO> countTopLocations(@Param("start") LocalDateTime start, @Param("limit") int limit,
                                       @Param("platform") String platform);

    @Select("SELECT IFNULL(NULLIF(message, ''), '未知') AS k, COUNT(*) AS v FROM sys_login_logs "
            + "WHERE login_time >= #{start} AND result = '失败' "
            + "AND (#{platform} IS NULL OR platform = #{platform}) GROUP BY k ORDER BY v DESC LIMIT #{limit}")
    List<KeyCountVO> countFailReasons(@Param("start") LocalDateTime start, @Param("limit") int limit,
                                      @Param("platform") String platform);
}
