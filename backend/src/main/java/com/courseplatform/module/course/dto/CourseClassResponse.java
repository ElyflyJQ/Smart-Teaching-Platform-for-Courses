package com.courseplatform.module.course.dto;

/** 已关联的班级摘要，不返回学生名单。 */
public record CourseClassResponse(Long id, String name, String grade, String major) {
}
