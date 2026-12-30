package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 成绩页的单题作答详情（成员 C）。
 *
 * @param myAnswer      我的作答
 * @param correctAnswer 正确答案，只有整份试卷已出分（GRADED）时才返回，否则为 null
 * @param analysis      解析，同样只在已出分时返回
 * @param isCorrect     客观题是否正确，主观题为 null
 * @param earnedScore   本题得分，主观题未批阅时为 null
 * @param fullScore     本题满分
 * @param pending       主观题是否还没批阅
 */
public record ResultAnswerDetail(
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
