package com.courseplatform.module.assignment.mapper;

import java.time.LocalDateTime;

/** 列表 SQL 的统计投影，不含作业或提交正文。 */
public record AssignmentSummaryRow(
        Long id, Long courseId, String courseName, Long classId, String className,
        String title, LocalDateTime startAt, LocalDateTime deadline,
        long submittedCount, long studentCount, Boolean mySubmitted
) {}
