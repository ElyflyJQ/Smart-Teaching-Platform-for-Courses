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
 * 新建考试请求（成员 C）。
 *
 * @param name            考试名称，同一教师同一课程下不能重复
 * @param courseName      课程名称（B 的课程模块合入前先存文本）
 * @param durationMinutes 考试时长（分钟）
 * @param startTime       开始时间
 * @param endTime         结束时间，必须晚于开始时间
 * @param classIds        参加考试的班级 ID，至少一个，必须是存在的班级
 * @param questions       试卷题目与分值，至少一道，不能重复选同一题
 */
public record ExamCreateRequest(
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
