package com.courseplatform.security.jwt;

import com.courseplatform.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JWT 工具单元测试（成员 A）。
 *
 * <p>作用：不依赖 Spring 容器或数据库，验证签发/解析、角色与用户声明、篡改拒绝与过期拒绝。</p>
 */
class JwtTokenProviderTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void createsAndParsesToken() {
        JwtTokenProvider provider = new JwtTokenProvider(SECRET, 60);
        String token = provider.createToken(7L, "teacher01", "TEACHER");

        JwtTokenProvider.JwtPayload payload = provider.parseToken(token);

        assertEquals(7L, payload.userId());
        assertEquals("teacher01", payload.username());
        assertEquals("TEACHER", payload.role());
        assertEquals(3600L, provider.getExpirationSeconds());
    }

    @Test
    void rejectsTamperedToken() {
        JwtTokenProvider provider = new JwtTokenProvider(SECRET, 60);
        String token = provider.createToken(7L, "teacher01", "TEACHER");

        assertThrows(BusinessException.class, () -> provider.parseToken(token + "tampered"));
    }

    @Test
    void rejectsExpiredToken() {
        JwtTokenProvider provider = new JwtTokenProvider(SECRET, -1);
        String token = provider.createToken(7L, "teacher01", "TEACHER");

        assertThrows(BusinessException.class, () -> provider.parseToken(token));
    }

    @Test
    void refusesToSignWhenSecretIsTooShort() {
        JwtTokenProvider provider = new JwtTokenProvider("too-short", 60);

        assertThrows(IllegalStateException.class, () -> provider.createToken(1L, "admin", "ADMIN"));
    }
}
