package com.courseplatform.module.schoolclass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 批量导入名单中的一行（成员 A）。
 *
 * @param studentNo 学号，同时作为新学生账号的登录用户名
 * @param realName  学生真实姓名
 */
public record StudentImportItem(
        @NotBlank(message = "学号不能为空")
        @Pattern(regexp = "^[A-Za-z0-9]{4,32}$", message = "学号须为4-32位字母或数字")
        String studentNo,

        @NotBlank(message = "姓名不能为空")
        @Size(max = 50, message = "姓名长度不能超过50位")
        String realName
) {
}

