package com.courseplatform.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改密码请求（成员 A）。
 *
 * @param oldPassword 原密码，必须与当前哈希匹配
 * @param newPassword 新密码，长度 6-64，且不能与原密码相同
 */
public record ChangePasswordRequest(
        @NotBlank(message = "请输入原密码")
        @Size(max = 64, message = "原密码长度不能超过64位")
        String oldPassword,

        @NotBlank(message = "请输入新密码")
        @Size(min = 6, max = 64, message = "新密码长度须为6-64位")
        String newPassword
) {
}

