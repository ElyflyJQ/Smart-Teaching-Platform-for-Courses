package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 教师端考试列表项（成员 C）。
 *
 * @param status         实时计算的状态：NOT_STARTED / IN_PROGRESS / ENDED
 * @param classNames     关联班级名称
 * @param questionCount  题目数量
 * @param totalScore     试卷总分
 * @param studentCount   关联班级学生总数
 * @param submittedCount 已交卷人数
 * @param gradedCount    已出分人数
 */
public record ExamListItemResponse(
        Long id,
        String name,
        String courseName,
        Integer durationMinutes,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String status,
        List<String> classNames,
        int questionCount,
        BigDecimal totalScore,
        int studentCount,
        int submittedCount,
        int gradedCount
) {
}
