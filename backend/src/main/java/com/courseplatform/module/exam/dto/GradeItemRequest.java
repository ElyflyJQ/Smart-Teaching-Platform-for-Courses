package com.courseplatform.module.exam.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * 给某道主观题打分的请求项（成员 C）。
 *
 * @param answerId 作答明细 ID，必须属于要批阅的那份交卷
 * @param score    得分，不能小于 0，且不能超过该题满分（在 Service 中校验）
 */
public record GradeItemRequest(
        @NotNull(message = "作答明细 ID 不能为空")
        @Positive(message = "作答明细 ID 不合法")
        Long answerId,

        @NotNull(message = "请输入得分")
        @DecimalMin(value = "0", message = "得分不能小于0")
        @Digits(integer = 5, fraction = 2, message = "得分最多保留两位小数")
        BigDecimal score
) {
}
