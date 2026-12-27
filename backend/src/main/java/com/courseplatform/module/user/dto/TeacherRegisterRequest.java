package com.courseplatform.module.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 教师自助注册请求（成员 A）。
 *
 * <p>角色由后端固定写为 TEACHER，请求体中即使附带 role 也不会生效。</p>
 */
public record TeacherRegisterRequest(
        @NotBlank(message = "请输入用户名")
        @Pattern(regexp = "^[A-Za-z0-9_]{4,50}$", message = "用户名须为4-50位字母、数字或下划线")
        String username,

        @NotBlank(message = "请输入密码")
        @Size(min = 6, max = 64, message = "密码长度须为6-64位")
        String password,

        @NotBlank(message = "请输入真实姓名")
        @Size(max = 50, message = "姓名长度不能超过50位")
        String realName,

        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱长度不能超过100位")
        String email,

        @Size(max = 20, message = "手机号长度不能超过20位")
        String phone
) {
}

