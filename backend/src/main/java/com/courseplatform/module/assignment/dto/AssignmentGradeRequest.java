package com.courseplatform.module.assignment.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** 不用 Integer 接收小数，避免 JSON 自动截断后绕过整数校验。 */
public record AssignmentGradeRequest(
        @NotNull(message = "请输入分数")
        @Digits(integer = 3, fraction = 0, message = "分数必须为整数")
        @Min(value = 0, message = "分数不能小于 0")
        @Max(value = 100, message = "分数不能大于 100") BigDecimal score,
        @Size(max = 1000, message = "评语最多 1000 个字符") String comment
) {}
