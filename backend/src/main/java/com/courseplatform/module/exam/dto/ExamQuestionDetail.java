package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 教师端试卷题目详情（成员 C），含答案、解析和分值。
 */
public record ExamQuestionDetail(
        Long questionId,
        String stem,
        String answerMode,
        String difficulty,
        String bankName,
        String typeName,
        List<ExamOption> options,
        String answer,
        String analysis,
        BigDecimal score,
        int sortOrder
) {
}
