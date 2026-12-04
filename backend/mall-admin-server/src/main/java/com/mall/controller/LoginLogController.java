package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.LoginLogBoardVO;
import com.mall.dto.SysLoginLogVO;
import com.mall.service.audit.LoginLogService;
import com.mall.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台-登录日志")
@RestController
@RequestMapping("/api/admin/login-logs")
@RequirePerm("system:login:view")
public class LoginLogController {

    private final LoginLogService loginLogService;

    public LoginLogController(LoginLogService loginLogService) {
        this.loginLogService = loginLogService;
    }

    @Operation(summary = "登录日志分页")
    @GetMapping
    public Result<PageResult<SysLoginLogVO>> page(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) String result,
                                                  @RequestParam(required = false) String platform) {
        return Result.ok(loginLogService.page(page, size, keyword, result, platform));
    }

    @Operation(summary = "登录日志看板（platform 为空=两端合计）")
    @GetMapping("/board")
    public Result<LoginLogBoardVO> board(@RequestParam(required = false) String platform) {
        return Result.ok(loginLogService.board(platform));
    }
}
