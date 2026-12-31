package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 教师批阅页的单题作答详情（成员 C），会返回正确答案和解析。
 *
 * @param answerId    作答明细 ID，批阅打分时提交这个 ID
 * @param pending     主观题是否未批阅
 * @param earnedScore 已得分，主观题未批阅时为 null
 * @param fullScore   本题满分
 */
public record SubmissionAnswerDetail(
        Long answerId,
        Long questionId,
        String stem,
        String answerMode,
        List<ExamOption> options,
        String myAnswer,
        String correctAnswer,
        String analysis,
        Boolean isCorrect,
        BigDecimal earnedScore,
        BigDecimal fullScore,
        boolean pending
) {
}
