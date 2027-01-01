package com.courseplatform.module.ai.controller;

import com.courseplatform.common.api.ApiResponse;
import com.courseplatform.common.api.PageQuery;
import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.ai.dto.AiConversationDetail;
import com.courseplatform.module.ai.dto.AiConversationRequest;
import com.courseplatform.module.ai.dto.AiConversationSummary;
import com.courseplatform.module.ai.dto.AiSendMessageRequest;
import com.courseplatform.module.ai.service.AiService;
import com.courseplatform.security.LoginUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 身份只从 JWT 认证主体读取，不接受客户端指定账号或消息角色。 */
@Tag(name = "课程 AI 助教（B）")
@RestController
@RequestMapping("/api/ai")
@Profile("!shell")
@PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
public class AiController {
    private final AiService service;

    public AiController(AiService service) {
        this.service = service;
    }

    @GetMapping("/conversations")
    public ApiResponse<PageResponse<AiConversationSummary>> list(
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.list(new PageQuery(page, size), operator));
    }

    @GetMapping("/conversations/{id}")
    public ApiResponse<AiConversationDetail> detail(@PathVariable("id") long id,
                                                   @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.detail(id, operator));
    }

    @PostMapping("/conversations")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AiConversationDetail> create(@Valid @RequestBody AiConversationRequest request,
                                                   @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.create(request, operator));
    }

    @PostMapping("/conversations/{id}/messages")
    public ApiResponse<AiConversationDetail> send(@PathVariable("id") long id,
            @Valid @RequestBody AiSendMessageRequest request, @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.send(id, request, operator));
    }

    @PostMapping("/conversations/assignment/{assignmentId}/analyze")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AiConversationDetail> analyze(@PathVariable("assignmentId") long assignmentId,
                                                    @AuthenticationPrincipal LoginUser operator) {
        return ApiResponse.success(service.analyze(assignmentId, operator));
    }
}
