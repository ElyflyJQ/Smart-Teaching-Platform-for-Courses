package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生作答页的考试详情（成员 C），不含任何答案。
 */
public record StudentExamDetailResponse(
        Long id,
        String name,
        String courseName,
        Integer durationMinutes,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String status,
        BigDecimal totalScore,
        List<StudentQuestionView> questions
) {
}
