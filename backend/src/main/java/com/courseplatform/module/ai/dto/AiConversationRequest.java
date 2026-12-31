package com.courseplatform.module.ai.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 创建本人会话，绑定与标题均可省略。 */
public record AiConversationRequest(
        @Positive(message = "课程 ID 必须为正整数") Long courseId,
        @Positive(message = "作业 ID 必须为正整数") Long assignmentId,
        @Size(max = 120, message = "标题最多 120 个字符") String title) {}
