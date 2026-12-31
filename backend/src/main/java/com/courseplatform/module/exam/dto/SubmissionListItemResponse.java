package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 教师端交卷列表项（成员 C）。
 *
 * @param pendingSubjectiveCount 还没批阅的主观题数量
 */
public record SubmissionListItemResponse(
        Long id,
        Long studentId,
        String studentNo,
        String studentName,
        String status,
        BigDecimal objectiveScore,
        BigDecimal subjectiveScore,
        BigDecimal totalScore,
        LocalDateTime submittedAt,
        LocalDateTime gradedAt,
        int pendingSubjectiveCount
) {
}
