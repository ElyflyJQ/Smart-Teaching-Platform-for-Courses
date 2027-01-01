package com.courseplatform.module.assignment.enums;

import java.time.LocalDateTime;

/** 作业时段状态，不落库；截止时刻本身不允许提交。 */
public enum AssignmentStatus {
    NOT_STARTED, IN_PROGRESS, CLOSED;

    public static AssignmentStatus at(LocalDateTime startAt, LocalDateTime deadline, LocalDateTime now) {
        if (now.isBefore(startAt)) {
            return NOT_STARTED;
        }
        return now.isBefore(deadline) ? IN_PROGRESS : CLOSED;
    }
}
