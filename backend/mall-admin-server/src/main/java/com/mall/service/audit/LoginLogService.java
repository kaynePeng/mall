package com.mall.service.audit;

import com.mall.common.PageResult;
import com.mall.dto.system.LoginLogBoardVO;
import com.mall.dto.system.SysLoginLogVO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 登录日志：写入（失败不阻断登录）与查询、看板统计。
 */
public interface LoginLogService {

    void record(HttpServletRequest request, String username, String realName, boolean success, String message);

    PageResult<SysLoginLogVO> page(long page, long pageSize, String keyword, String result, String platform);

    LoginLogBoardVO board(String platform);
}
