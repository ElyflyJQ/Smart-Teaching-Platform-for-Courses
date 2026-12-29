package com.courseplatform.module.user.dto;

import java.time.LocalDateTime;

/**
 * 管理员用户管理列表/详情响应（成员 A）。
 *
 * <p>用于 ADMIN 查看平台账号，只包含安全资料，不包含 passwordHash。
 * 学号、用户名、角色当前为只读，编辑接口只允许改姓名/邮箱/手机号。</p>
 */
public record AdminUserResponse(
        Long id,
        String username,
        String role,
        String realName,
        String studentNo,
        String email,
        String phone,
        Integer status,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

