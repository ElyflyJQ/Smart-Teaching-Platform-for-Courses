package com.courseplatform.module.assignment.dto;

import java.time.LocalDateTime;

public record AssignmentSubmissionResponse(
        Long id, String content, LocalDateTime submittedAt,
        Integer score, String comment, Long gradedBy, LocalDateTime gradedAt
) {}
