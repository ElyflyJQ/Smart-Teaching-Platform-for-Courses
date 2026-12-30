package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;

/**
 * 结果分析中的单题统计（成员 C）。
 *
 * <p>客观题看 correctCount / correctRate；主观题看 gradedCount / pendingCount / avgScore。
 * 不适用的字段返回 null，前端按 answerMode 决定显示哪些。</p>
 *
 * @param submittedCount 已交卷学生中这道题有作答记录的人数
 * @param correctCount   客观题答对人数（主观题为 null）
 * @param correctRate    客观题正确率百分比，保留两位小数（主观题为 null）
 * @param gradedCount    主观题已批阅人数（客观题为 null）
 * @param pendingCount   主观题待批阅人数（客观题为 null）
 * @param avgScore       平均得分，客观题按所有作答记录算，主观题按已批阅记录算；无记录时为 null
 */
public record QuestionAnalysisItem(
        Long questionId,
        String stem,
        String answerMode,
        String difficulty,
        BigDecimal fullScore,
        int submittedCount,
        Integer correctCount,
        BigDecimal correctRate,
        Integer gradedCount,
        Integer pendingCount,
        BigDecimal avgScore
) {
}
