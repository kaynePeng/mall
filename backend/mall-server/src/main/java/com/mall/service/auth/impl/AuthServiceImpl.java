package com.mall.service.auth.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.audit.LoginLogRecorder;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.WxProperties;
import com.mall.dto.user.LoginResp;
import com.mall.entity.user.User;
import com.mall.mapper.user.UserMapper;
import com.mall.security.JwtUtil;
import com.mall.wechat.WxClient;
import com.mall.service.auth.AuthService;
import com.mall.service.auth.SmsService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登录：两端 openid 分开存，优先用 unionid 归一到同一个 users 记录。
 * unionid 要求小程序与公众号绑定在同一个微信开放平台账号下，否则两端会各自注册一个用户。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final WxClient wxClient;
    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final WxProperties wxProperties;
    private final LoginLogRecorder loginLogRecorder;
    private final SmsService smsService;
    private final boolean devLoginEnabled;

    public AuthServiceImpl(WxClient wxClient, UserMapper userMapper, JwtUtil jwtUtil, WxProperties wxProperties,
                       LoginLogRecorder loginLogRecorder, SmsService smsService,
                       @Value("${app.dev-login-enabled:false}") boolean devLoginEnabled) {
        this.wxClient = wxClient;
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
        this.wxProperties = wxProperties;
        this.loginLogRecorder = loginLogRecorder;
        this.smsService = smsService;
        this.devLoginEnabled = devLoginEnabled;
    }

    @Override
    public SmsService.SendResult sendSmsCode(String phone) {
        return smsService.send(phone);
    }

    /**
     * H5 非微信环境的手机号验证码登录：按手机号找用户，没有就建一个真实用户记录。
     * 不写 openid，后续微信授权登录时按 unionid / openid 另建或补全，不做手机号合并。
     */
    @Transactional
    public LoginResp loginByPhone(String phone, String code, HttpServletRequest request) {
        smsService.verify(phone, code);
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getPhone, phone).last("limit 1"));
        boolean isNew = false;
        if (user == null) {
            user = new User();
            user.setPhone(phone);
            user.setStatus(1);
            user.setNickname("手机用户" + phone.substring(7));
            userMapper.insert(user);
            isNew = true;
            log.info("手机号注册 userId={} phone={}", user.getId(), phone);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            loginLogRecorder.record(request, "mall", phone, user.getNickname(), false, "该账号已停用");
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        loginLogRecorder.record(request, "mall", phone, user.getNickname(), true,
                "手机号登录成功" + (isNew ? "（新用户）" : ""));
        LoginResp resp = new LoginResp();
        resp.setToken(jwtUtil.createAccessToken(user.getId()));
        resp.setPhone(phone);
        resp.setIsNewUser(isNew);
        return resp;
    }

    @Transactional
    public LoginResp loginByMpCode(String code, HttpServletRequest request) {
        WxClient.WxSession session = wxClient.code2Session(code);
        return bind(session.openid(), session.unionid(), true, request, "小程序登录成功");
    }

    @Transactional
    public LoginResp loginByH5Code(String code, HttpServletRequest request) {
        WxClient.WxSession session = wxClient.oauth(code);
        return bind(session.openid(), session.unionid(), false, request, "H5 登录成功");
    }

    /**
     * 本地联调用：仅在 dev 配置开启时可用，创建的是真实用户记录与真实 JWT，
     * 不伪造支付等其它能力。生产环境该开关必须为 false。
     */
    @Transactional
    public LoginResp devLogin(HttpServletRequest request) {
        if (!devLoginEnabled) {
            throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "本地登录开关未开启");
        }
        // 固定 openid：本地反复登录复用同一个账号，购物车和订单不会每次刷新就丢
        return bind("dev_openid_local", "dev_unionid_local", true, request, "本地联调登录成功");
    }

    private LoginResp bind(String openid, String unionid, boolean isMp, HttpServletRequest request, String okMsg) {
        User user = null;
        if (unionid != null && !unionid.isBlank()) {
            user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .eq(User::getUnionid, unionid).last("limit 1"));
        }
        if (user == null) {
            user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .eq(isMp, User::getOpenidMp, openid)
                    .eq(!isMp, User::getOpenidH5, openid)
                    .last("limit 1"));
        }
        boolean isNew = false;
        if (user == null) {
            user = new User();
            user.setUnionid(unionid);
            user.setStatus(1);
            user.setNickname("微信用户");
            if (isMp) {
                user.setOpenidMp(openid);
            } else {
                user.setOpenidH5(openid);
            }
            userMapper.insert(user);
            isNew = true;
            log.info("新用户注册 userId={} unionid={}", user.getId(), unionid);
        } else {
            // 补全另一端 openid 与 unionid，避免同一人出现两条记录
            boolean changed = false;
            if (isMp && user.getOpenidMp() == null) {
                user.setOpenidMp(openid);
                changed = true;
            }
            if (!isMp && user.getOpenidH5() == null) {
                user.setOpenidH5(openid);
                changed = true;
            }
            if (user.getUnionid() == null && unionid != null) {
                user.setUnionid(unionid);
                changed = true;
            }
            if (changed) {
                userMapper.updateById(user);
            }
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            loginLogRecorder.record(request, "mall", openid, user.getNickname(), false, "该账号已停用");
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        loginLogRecorder.record(request, "mall", openid, user.getNickname(), true,
                okMsg + (isNew ? "（新用户）" : ""));

        LoginResp resp = new LoginResp();
        resp.setToken(jwtUtil.createAccessToken(user.getId()));
        resp.setOpenid(openid);
        resp.setUnionid(user.getUnionid());
        resp.setIsNewUser(isNew);
        return resp;
    }
}
