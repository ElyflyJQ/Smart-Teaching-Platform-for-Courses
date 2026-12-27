package com.courseplatform.module.schoolclass.dto;

import java.time.LocalDateTime;

/**
 * 班级列表项（成员 A）。
 *
 * <p>包含列表显示所需的班主任姓名、实时学生人数与成立时间；前端按年级、专业分组展示。</p>
 */
public record ClassListItemResponse(
        Long id,
        String name,
        String grade,
        String major,
        Long headTeacherId,
        String headTeacherName,
        long studentCount,
        LocalDateTime foundedAt
) {
}

