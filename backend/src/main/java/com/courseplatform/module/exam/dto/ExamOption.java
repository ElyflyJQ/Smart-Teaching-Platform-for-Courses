package com.courseplatform.module.exam.dto;

/**
 * 题目选项（成员 C 在 exam 模块内的只读视图）。
 *
 * <p>由 question 模块 QuestionBrief.optionsJson 解析得到，避免 exam 模块直接引用 question 的 dto 包。</p>
 *
 * @param key     选项标识，如 A、B
 * @param content 选项内容
 */
public record ExamOption(String key, String content) {
}
