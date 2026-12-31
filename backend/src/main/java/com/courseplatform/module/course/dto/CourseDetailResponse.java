package com.courseplatform.module.course.dto;

import java.util.List;

/** 教师课程详情及草稿写入结果；历史业务未接入时返回空数组。 */
public record CourseDetailResponse(
        Long id,
        String name,
        Long teacherId,
        String outline,
        String status,
        String teacherName,
        String introHtml,
        List<CourseClassResponse> classes,
        List<CourseHistoryItem> assignmentHistory,
        List<CourseHistoryItem> examHistory
) {
}
