package com.courseplatform.module.course.dto;

import jakarta.validation.constraints.NotBlank;

/** 提交目标状态；允许的流转由课程 Service 根据当前状态判断。 */
public record CourseStatusRequest(@NotBlank(message = "目标状态不能为空") String status) {
}
