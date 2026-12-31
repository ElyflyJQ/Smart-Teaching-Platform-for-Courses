package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 考试结果分析（成员 C）。
 *
 * <p>平均分、最高分、最低分、及格率、成绩分布只统计已出分（GRADED）的交卷；
 * 还没有已出分交卷时这些统计为 null，分布各区间人数为 0。
 * 及格线为试卷总分的 60%。</p>
 *
 * @param fullScore      试卷总分
 * @param passLine       及格线（总分 60%，两位小数）
 * @param studentCount   关联班级学生总数
 * @param submittedCount 已交卷人数
 * @param gradedCount    已出分人数
 * @param pendingCount   已交卷但待批阅人数
 * @param passRate       及格率百分比（已出分人数中达到及格线的比例），保留两位小数
 */
public record ExamAnalysisResponse(
        Long examId,
        String examName,
        BigDecimal fullScore,
        BigDecimal passLine,
        int studentCount,
        int submittedCount,
        int gradedCount,
        int pendingCount,
        BigDecimal avgScore,
        BigDecimal maxScore,
        BigDecimal minScore,
        BigDecimal passRate,
        List<ScoreBucket> distribution,
        List<QuestionAnalysisItem> questions
) {
}
