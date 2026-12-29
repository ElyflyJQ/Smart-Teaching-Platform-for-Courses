package com.courseplatform.security.jwt;

import com.courseplatform.common.exception.BusinessException;
import com.courseplatform.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * JWT 令牌签发与校验工具（成员 A）。
 *
 * <p>作用：登录成功后签发 HS256 访问令牌；过滤器收到 Bearer 令牌后验证签名、过期时间，
 * 并提取用户 ID、用户名、角色。密钥只来自环境变量 JWT_SECRET，源码中不保存真实密钥。</p>
 */
@Component
public class JwtTokenProvider {

    private static final int MIN_SECRET_BYTES = 32;

    private final byte[] secretBytes;
    private final long expirationMinutes;

    public JwtTokenProvider(
            @Value("${app.security.jwt.secret:}") String secret,
            @Value("${app.security.jwt.expiration-minutes:120}") long expirationMinutes) {
        this.secretBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMinutes = expirationMinutes;
    }

    /** 签发访问令牌；claims 包含用户 ID（subject）、username、role。 */
    public String createToken(Long userId, String username, String role) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(getExpirationSeconds());
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey())
                .compact();
    }

    /**
     * 校验并解析令牌。
     *
     * @throws BusinessException 令牌无效、被篡改或过期时抛出 401，不泄露底层异常细节
     */
    public JwtPayload parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Long userId = Long.valueOf(claims.getSubject());
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);
            if (username == null || role == null) {
                throw new IllegalArgumentException("JWT claims incomplete");
            }
            return new JwtPayload(userId, username, role);
        } catch (BusinessException ex) {
            throw ex;
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "登录状态无效或已过期，请重新登录");
        }
    }

    /** 保留按字段解析的便捷方法，均复用完整签名校验。 */
    public Long parseUserId(String token) {
        return parseToken(token).userId();
    }

    public String parseRole(String token) {
        return parseToken(token).role();
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60L;
    }

    private SecretKey signingKey() {
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET 未配置或长度不足32字节，请在环境变量中设置");
        }
        return Keys.hmacShaKeyFor(secretBytes);
    }

    /**
     * 经签名验证后的 JWT 载荷。
     *
     * @param userId   用户主键
     * @param username 登录用户名
     * @param role     ADMIN / TEACHER / STUDENT
     */
    public record JwtPayload(Long userId, String username, String role) {
    }
}

