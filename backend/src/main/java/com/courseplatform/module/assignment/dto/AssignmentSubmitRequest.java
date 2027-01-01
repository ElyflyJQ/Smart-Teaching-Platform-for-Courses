package com.courseplatform.module.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 仅接受学生本人提交的文本。 */
public record AssignmentSubmitRequest(
        @NotBlank(message = "提交内容不能为空")
        @Size(max = 10000, message = "提交内容最多 10000 个字符") String content
) {}
