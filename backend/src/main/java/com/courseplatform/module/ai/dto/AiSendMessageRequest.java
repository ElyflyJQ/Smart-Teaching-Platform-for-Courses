package com.courseplatform.module.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiSendMessageRequest(
        @NotBlank(message = "请输入学习问题")
        @Size(max = 2000, message = "学习问题最多 2000 个字符") String content) {}
