package com.courseplatform.module.question.dto;

import com.courseplatform.module.question.enums.AnswerMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 新建/编辑题型请求（成员 C）。
 *
 * @param courseName 所属课程名称
 * @param name       题型名称，如 单选题
 * @param answerMode 作答方式（客观题自动判分 / 主观题人工评分）
 * @param description 题型说明，可选
 */
public record QuestionTypeRequest(
        @NotBlank(message = "请输入课程名称")
        @Size(max = 100, message = "课程名称长度不能超过100位")
        String courseName,
        Long courseId,

        @NotBlank(message = "请输入题型名称")
        @Size(max = 50, message = "题型名称长度不能超过50位")
        String name,

        @NotNull(message = "请选择作答方式")
        AnswerMode answerMode,

        @Size(max = 255, message = "题型说明长度不能超过255位")
        String description
) {
}
