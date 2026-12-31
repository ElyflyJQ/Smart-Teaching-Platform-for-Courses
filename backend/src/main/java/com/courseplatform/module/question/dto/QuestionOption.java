package com.courseplatform.module.question.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 题目选项（成员 C）。
 *
 * <p>用于选择题的选项录入与展示：key 为选项编号（如 A、B、C），content 为选项内容。</p>
 */
public record QuestionOption(
        @NotBlank(message = "选项编号不能为空")
        @Size(max = 10, message = "选项编号长度不能超过10位")
        String key,

        @NotBlank(message = "选项内容不能为空")
        @Size(max = 1000, message = "选项内容长度不能超过1000字")
        String content
) {
}
