package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生查看自己某场考试的成绩（成员 C）。
 *
 * @param fullScore       试卷总分
 * @param status          交卷状态：SUBMITTED 待批阅（主观题还没批完）/ GRADED 已出分
 * @param objectiveScore  客观题得分（交卷时自动判分）
 * @param subjectiveScore 主观题得分（教师批阅后更新）
 * @param totalScore      我的总得分
 */
public record ExamResultResponse(
        Long examId,
        String examName,
        String courseName,
        BigDecimal fullScore,
        String status,
        BigDecimal objectiveScore,
        BigDecimal subjectiveScore,
        BigDecimal totalScore,
        LocalDateTime submittedAt,
        LocalDateTime gradedAt,
        List<ResultAnswerDetail> answers
) {
}
