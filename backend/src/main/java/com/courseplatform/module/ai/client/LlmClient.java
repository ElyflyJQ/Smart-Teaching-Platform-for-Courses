package com.courseplatform.module.ai.client;

import java.util.List;

/** 同步生成一条助教回复；业务层不依赖供应商 HTTP 协议。 */
public interface LlmClient {
    String complete(List<Message> messages);

    record Message(String role, String content) {}
}
