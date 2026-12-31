package com.courseplatform.module.exam.enums;

/**
 * 交卷记录状态（成员 C）。
 *
 * <p>SUBMITTED 表示已交卷但还有主观题没批阅完；GRADED 表示所有主观题都批阅完（或试卷没有主观题），
 * 成绩已出。</p>
 */
public enum SubmissionStatus {
    SUBMITTED,
    GRADED
}
