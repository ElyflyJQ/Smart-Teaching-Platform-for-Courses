package com.courseplatform.module.question.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 新建/编辑题库请求（成员 C）。
 *
 * @param name        题库名称
 * @param description 题库说明，可选
 */
public record QuestionBankRequest(
        @NotBlank(message = "请输入题库名称")
        @Size(max = 100, message = "题库名称长度不能超过100位")
        String name,

        @Size(max = 255, message = "题库说明长度不能超过255位")
        String description
) {
}
