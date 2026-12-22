package com.courseplatform.common.api;

import com.courseplatform.common.exception.ErrorCode;

import java.time.Instant;

/**
 * 统一 API 返回外壳。
 *
 * @param code      业务状态码，0 表示成功，其余见 {@link ErrorCode}
 * @param message   面向调用方的提示信息
 * @param data      业务数据，失败时通常为 null
 * @param timestamp 服务端生成响应的时刻
 * @param <T>       数据类型
 */
public record ApiResponse<T>(int code, String message, T data, Instant timestamp) {

    /** 构造成功响应。 */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), data, Instant.now());
    }

    /** 按错误码构造失败响应。 */
    public static <T> ApiResponse<T> failure(ErrorCode errorCode) {
        return failure(errorCode.getCode(), errorCode.getMessage());
    }

    /** 按自定义业务码与消息构造失败响应。 */
    public static <T> ApiResponse<T> failure(int code, String message) {
        return new ApiResponse<>(code, message, null, Instant.now());
    }

    /**
     * 模块外壳占位响应。
     * 作用：让尚未实现的控制器返回明确的“未实现”标记，避免悄悄返回成功。
     */
    public static <T> ApiResponse<T> notImplemented(String moduleName) {
        return failure(ErrorCode.NOT_IMPLEMENTED.getCode(), moduleName + "业务尚未实现（当前仅为项目外壳）");
    }
}

