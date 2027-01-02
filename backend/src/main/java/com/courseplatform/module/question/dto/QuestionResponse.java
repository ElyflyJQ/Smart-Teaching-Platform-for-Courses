package com.courseplatform.module.question.dto;

import com.courseplatform.module.question.enums.AnswerMode;
import com.courseplatform.module.question.enums.Difficulty;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 题目响应（成员 C，教师视角，包含答案与解析）。
 */
public record QuestionResponse(
        Long id,
        Long bankId,
        String bankName,
        Long typeId,
        String typeName,
        String courseName,
        Long courseId,
        java.util.List<Long> knowledgeIds,
        AnswerMode answerMode,
        String stem,
        List<QuestionOption> options,
        String answer,
        String analysis,
        Difficulty difficulty,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
