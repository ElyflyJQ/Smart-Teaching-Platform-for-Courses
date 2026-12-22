package com.courseplatform.security.jwt;

import org.springframework.stereotype.Component;

/**
 * JWT 令牌工具外壳（由成员 A 实现）。
 *
 * <p>拟提供的职责：签发访问令牌、解析并校验签名与过期时间、提取用户 ID 与角色。
 * 密钥和有效期从环境变量读取，禁止在代码或配置文件中写死。</p>
 *
 * <p>当前所有方法都只是占位，抛出 UnsupportedOperationException；在实现前不要接入控制器。</p>
 */
@Component
public class JwtTokenProvider {

    public String createToken(Long userId, String role) {
        throw new UnsupportedOperationException("TODO(A): 使用 JJWT 与 JWT_SECRET 实现令牌签发");
    }

    public Long parseUserId(String token) {
        throw new UnsupportedOperationException("TODO(A): 校验签名、过期时间并提取用户 ID");
    }

    public String parseRole(String token) {
        throw new UnsupportedOperationException("TODO(A): 从已验证令牌提取角色");
    }
}

