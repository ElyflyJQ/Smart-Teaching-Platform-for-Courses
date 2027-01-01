package com.courseplatform.module.assignment.dto;

import java.time.LocalDateTime;

/** 教师批改名单：submissionId 为空即未交；已离班的旧提交标记为非在册。 */
public record AssignmentRosterItemResponse(
        Long studentId, String studentName, String studentNo, boolean enrolled, Long submissionId,
        String content, LocalDateTime submittedAt, Integer score, String comment, Long gradedBy, LocalDateTime gradedAt
) {}
