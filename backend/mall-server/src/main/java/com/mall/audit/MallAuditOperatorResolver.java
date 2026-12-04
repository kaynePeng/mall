package com.mall.audit;

import com.mall.entity.User;
import com.mall.mapper.UserMapper;
import com.mall.security.UserContext;
import org.springframework.stereotype.Component;

/**
 * C 端（小程序 / H5）的操作人：UserContext 里的 userId 反查 users，登录名用 openid。
 * 未登录请求（如匿名浏览、加购前未登录）不记审计。
 */
@Component
public class MallAuditOperatorResolver implements AuditOperatorResolver {

    private final UserMapper userMapper;

    public MallAuditOperatorResolver(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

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
