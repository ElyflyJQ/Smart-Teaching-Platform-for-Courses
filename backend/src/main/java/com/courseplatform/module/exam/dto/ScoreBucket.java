package com.courseplatform.module.exam.dto;

/**
 * 成绩分布区间（成员 C）。
 *
 * @param label 区间名称，如 60-69分
 * @param count 落在该区间的人数
 */
public record ScoreBucket(String label, int count) {
}
