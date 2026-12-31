package com.courseplatform.module.assignment.dto;

import com.courseplatform.module.assignment.enums.AssignmentStatus;

import java.time.LocalDateTime;

/** 列表及详情公用摘要；teacher 请求的 mySubmitted 为 null。 */
public record AssignmentListItemResponse(
        Long id, Long courseId, String courseName, Long classId, String className,
        String title, LocalDateTime startAt, LocalDateTime deadline, AssignmentStatus status,
        long submittedCount, long studentCount, Boolean mySubmitted
) {}
