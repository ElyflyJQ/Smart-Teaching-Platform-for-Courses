package com.courseplatform.module.schoolclass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 按学号手动添加学生请求（成员 A）。
 *
 * <p>该操作只关联平台中已存在的学生账号，不自动创建账号；批量建号使用导入接口。</p>
 */
public record AddStudentRequest(
        @NotBlank(message = "请输入学号")
        @Pattern(regexp = "^[A-Za-z0-9]{4,32}$", message = "学号须为4-32位字母或数字")
        String studentNo
) {
}

