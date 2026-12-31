package com.courseplatform.module.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 编辑考试请求（成员 C），字段与新建一致。
 *
 * <p>只有未开始且还没有学生交卷的考试允许编辑；编辑时整体替换关联班级和试卷题目。</p>
 */
public record ExamUpdateRequest(
        @NotBlank(message = "请输入考试名称")
        @Size(max = 100, message = "考试名称不能超过100字")
        String name,

        @NotBlank(message = "请输入课程名称")
        @Size(max = 100, message = "课程名称不能超过100字")
        String courseName,

        @NotNull(message = "请输入考试时长")
        @Min(value = 1, message = "考试时长至少1分钟")
        @Max(value = 1440, message = "考试时长不能超过1440分钟")
        Integer durationMinutes,

        @NotNull(message = "请选择开始时间")
        LocalDateTime startTime,

        @NotNull(message = "请选择结束时间")
        LocalDateTime endTime,

        @NotEmpty(message = "至少选择一个班级")
        List<@NotNull(message = "班级 ID 不能为空") @Positive(message = "班级 ID 不合法") Long> classIds,

        @NotEmpty(message = "至少选择一道题目")
        List<@Valid ExamQuestionRequest> questions
) {
}
