package com.courseplatform.module.exam.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * 组卷时选择的一道题目及分值（成员 C）。
 *
 * @param questionId 题目 ID；教师只能选择自己创建的题目，管理员可选择任意题目
 * @param score      题目分值，大于 0，最多两位小数
 */
public record ExamQuestionRequest(
        @NotNull(message = "题目 ID 不能为空")
        @Positive(message = "题目 ID 不合法")
        Long questionId,

        @NotNull(message = "请输入题目分值")
        @DecimalMin(value = "0.01", message = "题目分值必须大于0")
        @Digits(integer = 5, fraction = 2, message = "题目分值最多保留两位小数")
        BigDecimal score
) {
}
