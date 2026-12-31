package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 教师端交卷与批阅详情（成员 C）。
 */
public record SubmissionDetailResponse(
        Long id,
        Long examId,
        String examName,
        Long studentId,
        String studentNo,
        String studentName,
        String status,
        BigDecimal objectiveScore,
        BigDecimal subjectiveScore,
        BigDecimal totalScore,
        LocalDateTime submittedAt,
        LocalDateTime gradedAt,
        List<SubmissionAnswerDetail> answers
) {
}
