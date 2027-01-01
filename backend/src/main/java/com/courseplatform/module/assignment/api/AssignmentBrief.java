package com.courseplatform.module.assignment.api;

import java.time.LocalDateTime;

/** 作业模块对外提供的只读摘要，不包含作业正文或提交信息。 */
public record AssignmentBrief(Long id, String title, LocalDateTime deadline) {
}
