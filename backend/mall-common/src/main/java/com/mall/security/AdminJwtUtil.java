package com.mall.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * 管理端 token：与 C 端共用密钥但带 scope=admin 声明。
 * 这样 C 端用户的 token 拿不到 /api/admin/**，也不用维护第二套密钥。
 */
@Component
public class AdminJwtUtil {

    public static final String SCOPE_ADMIN = "admin";

    private final SecretKey key;
    private final long accessMillis;

    public AdminJwtUtil(@Value("${app.jwt.secret}") String secret,
                        @Value("${app.admin.expire-minutes:480}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessMillis = expireMinutes * 60 * 1000;
    }

    public String createToken(Long adminId) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(adminId))
                .claim("scope", SCOPE_ADMIN)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessMillis))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}


