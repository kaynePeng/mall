package com.mall.audit;

import lombok.RequiredArgsConstructor;
import com.mall.entity.user.User;
import com.mall.mapper.user.UserMapper;
import com.mall.security.UserContext;
import org.springframework.stereotype.Component;

/**
 * C 端（小程序 / H5）的操作人：UserContext 里的 userId 反查 users，登录名用 openid。
 * 未登录请求（如匿名浏览、加购前未登录）不记审计。
 */
@Component
@RequiredArgsConstructor
public class MallAuditOperatorResolver implements AuditOperatorResolver {

    private final UserMapper userMapper;


    @Override
    public AuditOperator resolve() {
        Long userId = UserContext.get();
        if (userId == null) {
            return null;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return new AuditOperator(String.valueOf(userId), null, "mall");
        }
        String openid = user.getOpenidMp() != null ? user.getOpenidMp() : user.getOpenidH5();
        return new AuditOperator(openid == null ? String.valueOf(userId) : openid, user.getNickname(), "mall");
    }
}
