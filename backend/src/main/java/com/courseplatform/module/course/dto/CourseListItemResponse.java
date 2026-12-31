package com.courseplatform.module.course.dto;

/** 列表只返回摘要，不读取课程大纲或富文本。 */
public record CourseListItemResponse(Long id, String name, String status) {
}
