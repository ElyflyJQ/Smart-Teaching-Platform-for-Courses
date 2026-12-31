package com.courseplatform.module.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 学生交卷请求（成员 C）。
 *
 * <p>answers 可以只包含部分题目，没出现的题目按未作答处理。</p>
 */
public record ExamSubmitRequest(
        @NotNull(message = "提交内容不能为空")
        List<@Valid StudentAnswerRequest> answers
) {
}
