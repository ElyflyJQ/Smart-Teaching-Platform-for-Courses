package com.courseplatform.module.question.enums;

/**
 * 题型作答方式（成员 C）。
 *
 * <p>决定题目编辑页的录入形式与考试的判分方式：前四种为客观题，交卷时自动判分；
 * SUBJECTIVE 为主观题，需要教师批阅后给分。</p>
 */
public enum AnswerMode {

    /** 单选题：至少两个选项，答案为其中一个选项的 key。 */
    SINGLE_CHOICE,
    /** 多选题：至少两个选项，答案为若干选项 key，逗号分隔，判分时按集合比较。 */
    MULTIPLE_CHOICE,
    /** 判断题：选项固定为 T=正确、F=错误，答案为 T 或 F。 */
    TRUE_FALSE,
    /** 填空题：无选项，答案为参考文本；判分时去首尾空格后忽略大小写比较。 */
    FILL_BLANK,
    /** 简答题：无选项，答案为参考答案；由教师手动给分。 */
    SUBJECTIVE;

    /** 是否为客观题（可自动判分）。 */
    public boolean isObjective() {
        return this != SUBJECTIVE;
    }
}
