package com.courseplatform.module.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** 创建与编辑使用相同字段，创建人由后端识别。 */
public record AssignmentSaveRequest(
        @NotNull(message = "请选择课程") @Positive(message = "课程 ID 必须为正整数") Long courseId,
        @NotNull(message = "请选择班级") @Positive(message = "班级 ID 必须为正整数") Long classId,
        @NotBlank(message = "作业标题不能为空") @Size(max = 100, message = "标题最多 100 个字符") String title,
        @NotBlank(message = "作业要求不能为空") @Size(max = 10000, message = "要求最多 10000 个字符") String requirement,
        @NotNull(message = "请选择开始时间") LocalDateTime startAt,
        @NotNull(message = "请选择截止时间") LocalDateTime deadline,
        @Size(max=100) java.util.Set<@NotNull Long> knowledgeIds
) {
    public AssignmentSaveRequest(Long courseId,Long classId,String title,String requirement,LocalDateTime start,LocalDateTime deadline) {
        this(courseId,classId,title,requirement,start,deadline,null);
    }
}
