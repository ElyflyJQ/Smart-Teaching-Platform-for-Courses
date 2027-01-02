package com.courseplatform.module.question.dto;

import com.courseplatform.module.question.enums.AnswerMode;

import java.time.LocalDateTime;

/**
 * 题型响应（成员 C）。
 *
 * @param id          题型 ID
 * @param courseName  所属课程名称
 * @param name        题型名称
 * @param answerMode  作答方式
 * @param description 题型说明
 * @param bankCount   该题型下题库数量
 * @param questionCount 该题型下题目总数
 */
public record QuestionTypeResponse(
        Long id,
        String courseName,
        Long courseId,
        String name,
        AnswerMode answerMode,
        String description,
        long bankCount,
        long questionCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
