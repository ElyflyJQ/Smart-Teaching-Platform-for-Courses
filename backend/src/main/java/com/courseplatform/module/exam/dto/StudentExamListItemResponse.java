package com.courseplatform.module.exam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生端考试列表项（成员 C）。
 *
 * @param status           实时计算的考试状态
 * @param totalScore       试卷总分
 * @param questionCount    题目数量
 * @param submissionStatus 我的交卷状态，未交卷时为 null；SUBMITTED 待批阅，GRADED 已出分
 * @param myTotalScore     我的得分，只有已出分时才有值
 * @param canTake          当前是否可以进入作答：考试进行中且我还没交卷
 */
public record StudentExamListItemResponse(
        Long id,
        String name,
        String courseName,
        Integer durationMinutes,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String status,
        BigDecimal totalScore,
        int questionCount,
        String submissionStatus,
        BigDecimal myTotalScore,
        boolean canTake
) {
}
