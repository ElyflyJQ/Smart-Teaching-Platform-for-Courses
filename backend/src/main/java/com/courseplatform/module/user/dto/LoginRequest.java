package com.courseplatform.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录请求（成员 A）。
 *
 * @param username 登录用户名
 * @param password 明文密码，仅用于本次校验，不落库、不写日志
 */
public record LoginRequest(
        @NotBlank(message = "请输入用户名")
        @Size(max = 50, message = "用户名长度不能超过50位")
        String username,

        @NotBlank(message = "请输入密码")
        @Size(max = 64, message = "密码长度不能超过64位")
        String password
) {
}

