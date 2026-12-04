package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.LoginReq;
import com.mall.dto.LoginResp;
import com.mall.dto.PhoneLoginReq;
import com.mall.dto.SmsSendReq;
import com.mall.dto.SmsSendVO;
import com.mall.service.auth.AuthService;
import com.mall.service.auth.SmsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录接口：/api/auth/** 由 AuthInterceptor 白名单放过。
 */
@Tag(name = "登录")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "小程序登录（code2Session）")
    @PostMapping("/login/weixin")
    public Result<LoginResp> loginByWeixin(@RequestBody @Valid LoginReq req, HttpServletRequest request) {
        return Result.ok(authService.loginByMpCode(req.getCode(), request));
    }

    @Operation(summary = "H5 公众号网页授权登录")
    @PostMapping("/login/h5")
    public Result<LoginResp> loginByH5(@RequestBody @Valid LoginReq req, HttpServletRequest request) {
        return Result.ok(authService.loginByH5Code(req.getCode(), request));
    }

    @Operation(summary = "发送短信验证码")
    @PostMapping("/sms/send")
    public Result<SmsSendVO> sendSms(@RequestBody @Valid SmsSendReq req) {
        SmsService.SendResult result = authService.sendSmsCode(req.getPhone());
        SmsSendVO vo = new SmsSendVO();
        vo.setExpireSeconds(result.expireSeconds());
        vo.setDevCode(result.devCode());
        return Result.ok(vo);
    }

    @Operation(summary = "手机号验证码登录（H5 非微信环境）")
    @PostMapping("/login/phone")
    public Result<LoginResp> loginByPhone(@RequestBody @Valid PhoneLoginReq req, HttpServletRequest request) {
        return Result.ok(authService.loginByPhone(req.getPhone(), req.getCode(), request));
    }

    @Operation(summary = "本地联调登录（仅 dev 环境开启）")
    @PostMapping("/login/dev")
    public Result<LoginResp> loginDev(HttpServletRequest request) {
        return Result.ok(authService.devLogin(request));
    }
}
