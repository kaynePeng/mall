package com.mall.audit;

import com.mall.entity.SysLoginLog;
import com.mall.mapper.SysLoginLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 登录日志记账（两端共用）：admin-server 与 mall-server 各调各的，platform 区分端。
 */
@Component
public class LoginLogRecorder {

    private static final Logger log = LoggerFactory.getLogger(LoginLogRecorder.class);

    private final SysLoginLogMapper loginLogMapper;

    public LoginLogRecorder(SysLoginLogMapper loginLogMapper) {
        this.loginLogMapper = loginLogMapper;
    }

    /** 记账失败不影响登录本身 */
    public void record(HttpServletRequest request, String platform, String username, String realName,
                       boolean success, String message) {
        try {
            SysLoginLog row = new SysLoginLog();
            row.setPlatform(platform);
            row.setUsername(username);
            row.setRealName(realName);
            row.setIp(clientIp(request));
            String ua = request == null ? null : request.getHeader("User-Agent");
            row.setUserAgent(ua != null && ua.length() > 255 ? ua.substring(0, 255) : ua);
            row.setResult(success ? "成功" : "失败");
            row.setMessage(message);
            row.setLoginTime(LocalDateTime.now());
            loginLogMapper.insert(row);
        } catch (Exception e) {
            log.warn("登录日志落库失败 username={}", username, e);
        }
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
