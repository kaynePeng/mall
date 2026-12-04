package com.mall.service.audit.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.audit.LoginLogRecorder;
import com.mall.common.KeyCountVO;
import com.mall.common.PageResult;
import com.mall.dto.LoginLogBoardVO;
import com.mall.dto.LoginLogFailVO;
import com.mall.dto.LoginLogOverviewVO;
import com.mall.dto.SysLoginLogVO;
import com.mall.entity.SysLoginLog;
import com.mall.mapper.SysLoginLogMapper;
import com.mall.service.audit.LoginLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录日志：登录时记账 + 分页查询 + 看板统计。
 */
@Service
public class LoginLogServiceImpl implements LoginLogService {

    private static final String SUCCESS = "成功";
    private static final String FAIL = "失败";
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysLoginLogMapper loginLogMapper;
    private final LoginLogRecorder loginLogRecorder;

    public LoginLogServiceImpl(SysLoginLogMapper loginLogMapper, LoginLogRecorder loginLogRecorder) {
        this.loginLogMapper = loginLogMapper;
        this.loginLogRecorder = loginLogRecorder;
    }

    /** 登录日志落库失败不阻断登录 */
    public void record(HttpServletRequest request, String username, String realName, boolean success, String message) {
        loginLogRecorder.record(request, "admin", username, realName, success, message);
    }

    public PageResult<SysLoginLogVO> page(long page, long pageSize, String keyword, String result, String platform) {
        LambdaQueryWrapper<SysLoginLog> w = new LambdaQueryWrapper<SysLoginLog>()
                .orderByDesc(SysLoginLog::getLoginTime)
                .orderByDesc(SysLoginLog::getId);
        if (platform != null && !platform.isBlank()) {
            w.eq(SysLoginLog::getPlatform, platform);
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            w.and(q -> q.like(SysLoginLog::getUsername, k)
                    .or().like(SysLoginLog::getRealName, k)
                    .or().like(SysLoginLog::getIp, k)
                    .or().like(SysLoginLog::getLocation, k));
        }
        if (result != null && !result.isBlank()) {
            w.eq(SysLoginLog::getResult, result);
        }
        Page<SysLoginLog> p = loginLogMapper.selectPage(new Page<>(page, pageSize), w);
        return PageResult.of(p.getTotal(), page, pageSize, p.getRecords().stream().map(this::toVO).toList());
    }

    /** platform 为 null 时统计两端合计 */
    public LoginLogBoardVO board(String platform) {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime weekStart = today.minusDays(6).atStartOfDay();

        long todayTotal = countSince(todayStart, null, platform);
        long todaySuccess = countSince(todayStart, SUCCESS, platform);
        LoginLogOverviewVO ov = new LoginLogOverviewVO();
        ov.setTodayTotal(todayTotal);
        ov.setTodaySuccess(todaySuccess);
        ov.setTodayFail(todayTotal - todaySuccess);
        ov.setTodayFailRate(todayTotal == 0 ? 0D : Math.round((todayTotal - todaySuccess) * 1000.0 / todayTotal) / 10.0);
        ov.setTodayUsers(loginLogMapper.countDistinctUsers(todayStart, platform));
        ov.setWeekTotal(countSince(weekStart, null, platform));
        ov.setWeekFail(countSince(weekStart, FAIL, platform));
        ov.setTotal(loginLogMapper.selectCount(
                new LambdaQueryWrapper<SysLoginLog>().eq(platform != null && !platform.isBlank(),
                        SysLoginLog::getPlatform, platform)));

        LoginLogBoardVO vo = new LoginLogBoardVO();
        vo.setOverview(ov);

        // 近 14 天趋势：缺数据的日期补 0，折线才不断
        LocalDateTime trendStart = today.minusDays(13).atStartOfDay();
        Map<String, Long> successMap = toMap(loginLogMapper.countByDay(trendStart, SUCCESS, platform));
        Map<String, Long> failMap = toMap(loginLogMapper.countByDay(trendStart, FAIL, platform));
        List<String> dates = new ArrayList<>(14);
        List<Long> success = new ArrayList<>(14);
        List<Long> fail = new ArrayList<>(14);
        for (int i = 13; i >= 0; i--) {
            String d = today.minusDays(i).format(DAY_FMT);
            dates.add(d);
            success.add(successMap.getOrDefault(d, 0L));
            fail.add(failMap.getOrDefault(d, 0L));
        }
        vo.setDates(dates);
        vo.setSuccess(success);
        vo.setFail(fail);

        Map<String, Long> hourMap = toMap(loginLogMapper.countByHour(todayStart, platform));
        List<Long> hourly = new ArrayList<>(24);
        for (int h = 0; h < 24; h++) {
            hourly.add(hourMap.getOrDefault(String.format("%02d", h), 0L));
        }
        vo.setHourly(hourly);
        vo.setTopUsers(loginLogMapper.countTopUsers(weekStart, 8, platform));
        vo.setTopLocations(loginLogMapper.countTopLocations(weekStart, 8, platform));
        vo.setFailReasons(loginLogMapper.countFailReasons(weekStart, 6, platform));

        Page<SysLoginLog> failPage = loginLogMapper.selectPage(new Page<>(1, 10),
                new LambdaQueryWrapper<SysLoginLog>()
                        .eq(SysLoginLog::getResult, FAIL)
                        .eq(platform != null && !platform.isBlank(), SysLoginLog::getPlatform, platform)
                        .orderByDesc(SysLoginLog::getLoginTime)
                        .orderByDesc(SysLoginLog::getId));
        vo.setRecentFails(failPage.getRecords().stream().map(this::toFailVO).toList());
        vo.setUpdatedAt(LocalDateTime.now().format(TIME_FMT));
        return vo;
    }

    private long countSince(LocalDateTime start, String result, String platform) {
        LambdaQueryWrapper<SysLoginLog> w = new LambdaQueryWrapper<SysLoginLog>()
                .ge(SysLoginLog::getLoginTime, start)
                .eq(platform != null && !platform.isBlank(), SysLoginLog::getPlatform, platform);
        if (result != null) {
            w.eq(SysLoginLog::getResult, result);
        }
        return loginLogMapper.selectCount(w);
    }

    private Map<String, Long> toMap(List<KeyCountVO> rows) {
        Map<String, Long> m = new LinkedHashMap<>();
        rows.forEach(r -> m.put(r.getK(), r.getV()));
        return m;
    }

    private SysLoginLogVO toVO(SysLoginLog log) {
        SysLoginLogVO vo = new SysLoginLogVO();
        BeanUtils.copyProperties(log, vo);
        return vo;
    }

    private LoginLogFailVO toFailVO(SysLoginLog log) {
        LoginLogFailVO vo = new LoginLogFailVO();
        BeanUtils.copyProperties(log, vo);
        return vo;
    }
}
