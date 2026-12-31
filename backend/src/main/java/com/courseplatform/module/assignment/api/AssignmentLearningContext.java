package com.courseplatform.module.assignment.api;

import java.time.LocalDateTime;

/** 作业题目上下文，不包含学生正文、批改结果或名单。 */
public record AssignmentLearningContext(Long id, Long courseId, String title, String requirement,
                                        LocalDateTime deadline) {}
