package com.courseplatform.module.course.api;

/** 跨模块使用的课程摘要，至少包含课程 ID 与名称。 */
public record CourseLearningContext(Long id, String name) {}
