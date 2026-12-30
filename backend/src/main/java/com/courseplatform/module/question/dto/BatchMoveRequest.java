package com.courseplatform.module.question.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * 批量移动题目到其他题库请求（成员 C）。
 *
 * @param ids          要移动的题目 ID
 * @param targetBankId 目标题库 ID，必须属于同一教师且题型作答方式与原题库一致
 */
public record BatchMoveRequest(
        @NotEmpty(message = "请先选择要操作的题目")
        List<@NotNull(message = "题目 ID 不能为空") @Positive(message = "题目 ID 不合法") Long> ids,

        @NotNull(message = "请选择目标题库")
        @Positive(message = "目标题库 ID 不合法")
        Long targetBankId
) {
}
