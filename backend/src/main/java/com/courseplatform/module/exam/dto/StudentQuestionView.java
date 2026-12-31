package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学生作答页看到的题目（成员 C），不含答案与解析。
 */
public record StudentQuestionView(
        Long questionId,
        String stem,
        String answerMode,
        List<ExamOption> options,
        BigDecimal score,
        int sortOrder
) {
}
