package com.scms.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具：生成与解析 token。
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expireMillis;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire-minutes}") long expireMinutes) {
        // jjwt 要求 key 长度足够；不足时做简单填充（演示环境）
        String s = secret == null ? "" : secret;
        if (s.length() < 32) {
            s = String.format("%-32s", s).replace(' ', '0');
        }
        this.key = Keys.hmacShaKeyFor(s.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireMinutes * 60 * 1000L;
    }

    public String generateToken(LoginUser user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", user.getUserId());
        claims.put("role", user.getRole());
        claims.put("refId", user.getRefId());
        claims.put("name", user.getName());
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(claims)
                .subject(user.getUsername())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireMillis))
                .signWith(key)
                .compact();
    }

    public LoginUser parseToken(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload();
        LoginUser user = new LoginUser();
        user.setUsername(claims.getSubject());
        user.setUserId(claims.get("uid", Integer.class));
        user.setRole(claims.get("role", String.class));
        user.setRefId(claims.get("refId", Integer.class));
        user.setName(claims.get("name", String.class));
        return user;
    }
}
