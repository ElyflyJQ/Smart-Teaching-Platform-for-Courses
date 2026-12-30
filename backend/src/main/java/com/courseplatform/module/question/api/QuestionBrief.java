package com.courseplatform.module.question.api;

/**
 * 题目只读快照（question 模块对外端口，供 exam 模块组卷、判分与结果分析使用）。
 *
 * <p>只读 DTO，不直接暴露实体；optionsJson 为选项 JSON 文本，answerMode 为作答方式枚举名，
 * difficulty 为难度枚举名。exam 模块不得直接查询 question 系列表。</p>
 */
public record QuestionBrief(
        Long id,
        Long bankId,
        String bankName,
        Long typeId,
        String typeName,
        String courseName,
        String answerMode,
        String stem,
        String optionsJson,
        String answer,
        String analysis,
        String difficulty,
        Long createdBy
) {
}
