package com.courseplatform.module.ai.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 消息按写入顺序返回，始终按纯文本处理。 */
public record AiConversationDetail(AiConversationSummary conversation, List<Message> messages) {
    public record Message(Long id, String role, String content, LocalDateTime createdAt) {}
}
