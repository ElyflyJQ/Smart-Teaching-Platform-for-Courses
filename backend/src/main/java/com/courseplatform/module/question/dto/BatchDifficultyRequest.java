package com.courseplatform.module.question.dto;

import com.courseplatform.module.question.enums.Difficulty;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * 批量修改题目难度请求（成员 C）。
 */
public record BatchDifficultyRequest(
        @NotEmpty(message = "请先选择要操作的题目")
        List<@NotNull(message = "题目 ID 不能为空") @Positive(message = "题目 ID 不合法") Long> ids,

        @NotNull(message = "请选择难度")
        Difficulty difficulty
) {
}
