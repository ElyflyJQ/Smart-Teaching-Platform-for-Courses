package com.courseplatform.module.assignment.dto;

import java.util.List;

/** 候选班级携带 courseId，供前端联动；教师能看到尚未关联班级的自有课程。 */
public record AssignmentOptionsResponse(List<CourseOption> courses, List<ClassOption> classes) {
    public record CourseOption(Long id, String name) {}
    public record ClassOption(Long courseId, Long id, String name, String grade, String major) {}
}
