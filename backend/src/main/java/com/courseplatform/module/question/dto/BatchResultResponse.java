package com.courseplatform.module.question.dto;

/**
 * 批量操作结果（成员 C）。
 *
 * @param affected 实际处理的题目数量
 */
public record BatchResultResponse(int affected) {
}
