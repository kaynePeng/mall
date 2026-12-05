package com.mall.service.auth;

import com.mall.dto.user.LoginResp;
import jakarta.servlet.http.HttpServletRequest;

/**
 * C 端登录：小程序 code、H5 静默授权、本地联调三条入口，都归结到同一个 users 记录。
 */
public interface AuthService {

    LoginResp loginByMpCode(String code, HttpServletRequest request);

    LoginResp loginByH5Code(String code, HttpServletRequest request);

    LoginResp devLogin(HttpServletRequest request);

    LoginResp loginByPhone(String phone, String code, HttpServletRequest request);

    SmsService.SendResult sendSmsCode(String phone);
}
