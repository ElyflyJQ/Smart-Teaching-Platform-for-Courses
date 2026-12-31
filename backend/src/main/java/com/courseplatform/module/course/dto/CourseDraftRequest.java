package com.courseplatform.module.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 创建和编辑草稿只接收教师可录入的字段，不接收课程状态或归属。 */
public record CourseDraftRequest(
        @NotBlank(message = "课程名称不能为空")
        @Size(max = 100, message = "课程名称不能超过100个字符")
        String name,

        @Size(max = 10000, message = "课程大纲不能超过10000个字符")
        String outline,

        @Size(max = 50000, message = "课程介绍不能超过50000个字符")
        String introHtml,

        @Size(max = 100, message = "最多关联100个班级")
        List<@NotNull(message = "班级 ID 不能为空") @Positive(message = "班级 ID 必须为正整数") Long> classIds
) {
}
