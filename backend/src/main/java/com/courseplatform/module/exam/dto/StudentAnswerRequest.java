package com.courseplatform.module.exam.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 学生单题作答（成员 C）。
 *
 * @param questionId 题目 ID，必须是本试卷里的题目
 * @param answerText 作答文本：单选/判断为单个 key，多选为逗号分隔的多个 key，填空/简答为文本；未作答可为空
 */
public record StudentAnswerRequest(
        @NotNull(message = "题目 ID 不能为空")
        @Positive(message = "题目 ID 不合法")
        Long questionId,

        @Size(max = 5000, message = "答案长度不能超过5000字")
        String answerText
) {
}
