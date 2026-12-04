package com.mall.wechat;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.config.WxProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * 微信开放接口：小程序 code2Session、公众号网页授权。
 * 只做协议调用，用户落库与 token 签发在 AuthService。
 */
@Component
public class WxClient {

    private final WxProperties props;
    private final RestClient restClient = RestClient.create();

    public WxClient(WxProperties props) {
        this.props = props;
    }

    /** 小程序登录凭证校验，换取 openid / session_key / unionid */
    public WxSession code2Session(String code) {
        if (!props.loginConfigured()) {
            throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "小程序 AppID/AppSecret 未配置，无法登录");
        }
        Map<?, ?> body = restClient.get()
                .uri("https://api.weixin.qq.com/sns/jscode2session?appid={appid}&secret={secret}"
                        + "&js_code={code}&grant_type=authorization_code",
                        props.getAppId(), props.getAppSecret(), code)
                .retrieve()
                .body(Map.class);
        Integer errcode = body == null ? null : (Integer) body.get("errcode");
        if (body == null || (errcode != null && errcode != 0)) {
            throw new BusinessException(ErrorCode.USER_INVALID_CODE,
                    "微信登录失败：" + (body == null ? "空响应" : body.get("errmsg")));
        }
        return new WxSession(str(body.get("openid")), str(body.get("unionid")), str(body.get("session_key")));
    }

    /** 公众号网页授权：用 code 换 access_token 与 openid */
    public WxSession oauth(String code) {
        if (!props.h5LoginConfigured()) {
            throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, "公众号 AppID/AppSecret 未配置，无法网页授权");
        }
        Map<?, ?> body = restClient.get()
                .uri("https://api.weixin.qq.com/sns/oauth2/access_token?appid={appid}&secret={secret}"
                        + "&code={code}&grant_type=authorization_code",
                        props.getH5AppId(), props.getH5AppSecret(), code)
                .retrieve()
                .body(Map.class);
        Integer errcode = body == null ? null : (Integer) body.get("errcode");
        if (body == null || (errcode != null && errcode != 0)) {
            throw new BusinessException(ErrorCode.USER_INVALID_CODE,
                    "网页授权失败：" + (body == null ? "空响应" : body.get("errmsg")));
        }
        return new WxSession(str(body.get("openid")), str(body.get("unionid")), null);
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    public record WxSession(String openid, String unionid, String sessionKey) {
    }
}
