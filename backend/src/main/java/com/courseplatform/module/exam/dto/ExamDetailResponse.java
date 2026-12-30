package com.courseplatform.module.exam.dto;

import com.courseplatform.module.schoolclass.api.ClassBrief;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 教师端考试详情（成员 C）。
 *
 * @param status       实时计算的状态
 * @param classes      关联班级（来自 schoolclass 只读接口）
 * @param questions    试卷题目（按顺序）
 * @param totalScore   试卷总分
 * @param studentCount 关联班级学生总数
 * @param canModify    是否可以编辑/删除：未开始且无人交卷
 */
public record ExamDetailResponse(
        Long id,
        String name,
        String courseName,
        Integer durationMinutes,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String status,
        List<ClassBrief> classes,
        List<ExamQuestionDetail> questions,
        BigDecimal totalScore,
        int studentCount,
        int submittedCount,
        boolean canModify,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
