package com.courseplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 统一业务错误码约定。
 *
 * <p>作用：前后端对失败含义使用同一套编码；HTTP 状态与业务 code 同时保留，便于定位问题。</p>
 */
public enum ErrorCode {

    SUCCESS(0, "成功", HttpStatus.OK),
    BAD_REQUEST(40000, "请求参数错误", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(40100, "未登录或登录已过期", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(40300, "无权执行该操作", HttpStatus.FORBIDDEN),
    NOT_FOUND(40400, "资源不存在", HttpStatus.NOT_FOUND),
    CONFLICT(40900, "资源状态冲突", HttpStatus.CONFLICT),
    INTERNAL_ERROR(50000, "服务器内部错误", HttpStatus.INTERNAL_SERVER_ERROR),
    NOT_IMPLEMENTED(50100, "功能尚未实现", HttpStatus.NOT_IMPLEMENTED),
    AI_UNAVAILABLE(50301, "AI 助教暂不可用，请稍后重试", HttpStatus.SERVICE_UNAVAILABLE);

    private final int code;
    private final String message;
    private final HttpStatus status;

    ErrorCode(int code, String message, HttpStatus status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getStatus() {
        return status;
    }
}

