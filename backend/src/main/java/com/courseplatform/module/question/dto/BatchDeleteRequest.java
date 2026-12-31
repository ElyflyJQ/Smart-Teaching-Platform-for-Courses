package com.courseplatform.module.question.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * 批量删除题目请求（成员 C）。
 */
public record BatchDeleteRequest(
        @NotEmpty(message = "请先选择要操作的题目")
        List<@NotNull(message = "题目 ID 不能为空") @Positive(message = "题目 ID 不合法") Long> ids
) {
}
