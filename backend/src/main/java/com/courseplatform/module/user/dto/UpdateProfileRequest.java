package com.courseplatform.module.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改本人资料请求（成员 A）。
 *
 * <p>只允许修改姓名、邮箱、手机号；角色、学号、用户名、状态不能由该接口修改。</p>
 */
public record UpdateProfileRequest(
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

