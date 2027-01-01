package com.courseplatform.module.ai.service;

import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.ai.dto.AiConversationDetail;
import com.courseplatform.module.ai.dto.AiConversationRequest;
import com.courseplatform.module.ai.dto.AiConversationSummary;
import com.courseplatform.module.ai.dto.AiSendMessageRequest;
import com.courseplatform.security.LoginUser;

/** 当前登录账号本人的会话、历史、学习问答及作业解析。 */
public interface AiService {
    PageResponse<AiConversationSummary> list(PageQuery page, LoginUser operator);
    AiConversationDetail detail(long id, LoginUser operator);
    AiConversationDetail create(AiConversationRequest request, LoginUser operator);
    AiConversationDetail send(long id, AiSendMessageRequest request, LoginUser operator);
    AiConversationDetail analyze(long assignmentId, LoginUser operator);
}
