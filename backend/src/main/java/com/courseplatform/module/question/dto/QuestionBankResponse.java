package com.courseplatform.module.question.dto;

import com.courseplatform.module.question.enums.AnswerMode;

import java.time.LocalDateTime;

/**
 * 题库响应（成员 C）。
 *
 * <p>包含所属题型、课程与题目数量，便于题库列表和批量移动目标题库的下拉展示。</p>
 */
public record QuestionBankResponse(
        Long id,
        Long typeId,
        String typeName,
        String courseName,
        Long courseId,
        AnswerMode answerMode,
        String name,
        String description,
        long questionCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
