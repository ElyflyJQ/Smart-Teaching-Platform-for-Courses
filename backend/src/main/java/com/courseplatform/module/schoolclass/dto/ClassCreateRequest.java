package com.courseplatform.module.schoolclass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 创建班级请求（成员 A）。
 *
 * @param grade         年级，如 2024级
 * @param major         专业
 * @param name          班级名称
 * @param headTeacherId 班主任教师账号 ID
 */
public record ClassCreateRequest(
        @NotBlank(message = "请输入年级")
        @Size(max = 20, message = "年级长度不能超过20位")
        String grade,

        @NotBlank(message = "请输入专业")
        @Size(max = 50, message = "专业长度不能超过50位")
        String major,

        @NotBlank(message = "请输入班级名称")
        @Size(max = 50, message = "班级名称长度不能超过50位")
        String name,

        @NotNull(message = "请选择班主任教师")
        @Positive(message = "班主任 ID 不合法")
        Long headTeacherId
) {
}

