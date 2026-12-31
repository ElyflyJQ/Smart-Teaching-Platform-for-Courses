package com.courseplatform.module.exam.enums;

import java.time.LocalDateTime;

/**
 * 考试状态（成员 C）。
 *
 * <p>不落库，按当前时间与考试的起止时间实时计算：未到开始时间为 NOT_STARTED，
 * 起止时间之间为 IN_PROGRESS，超过结束时间为 ENDED。</p>
 */
public enum ExamStatus {
    NOT_STARTED,
    IN_PROGRESS,
    ENDED;

    public static ExamStatus of(LocalDateTime startTime, LocalDateTime endTime) {
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(startTime)) {
            return NOT_STARTED;
        }
        if (now.isAfter(endTime)) {
            return ENDED;
        }
        return IN_PROGRESS;
    }
}
