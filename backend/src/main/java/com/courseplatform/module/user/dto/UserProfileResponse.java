package com.courseplatform.module.user.dto;

import java.time.LocalDateTime;

/**
 * 当前用户资料响应（成员 A）。
 *
 * <p>作用：前端登录态与个人中心使用，只暴露安全字段，不包含 passwordHash。</p>
 */
public record UserProfileResponse(
        Long id,
        String username,
        String role,
        String realName,
        String studentNo,
        String email,
        String phone,
        Integer status,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}

