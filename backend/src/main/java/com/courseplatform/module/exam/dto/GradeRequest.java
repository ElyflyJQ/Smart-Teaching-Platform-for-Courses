package com.courseplatform.module.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 教师批阅主观题请求（成员 C）。
 *
 * <p>可以一次提交一份交卷的全部或部分主观题分数；当所有主观题都有分数后，
 * 交卷状态变为 GRADED 并记录出分时间。</p>
 */
public record GradeRequest(
        @NotEmpty(message = "请至少填写一道主观题的分数")
        List<@Valid GradeItemRequest> answers
) {
}
