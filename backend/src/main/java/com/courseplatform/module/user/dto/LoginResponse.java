package com.courseplatform.module.user.dto;

/**
 * 登录成功响应（成员 A）。
 *
 * @param token              JWT，前端以 Authorization: Bearer 携带
 * @param tokenType          固定为 Bearer
 * @param expiresInSeconds   令牌有效秒数
 * @param user               当前用户安全资料
 */
public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserProfileResponse user
) {
}

