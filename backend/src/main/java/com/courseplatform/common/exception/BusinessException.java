package com.courseplatform.common.exception;

/**
 * 可预期的业务异常。
 *
 * <p>作用：各模块遇到参数不合法、无权访问、状态冲突等可预期错误时抛出，
 * 由 {@link GlobalExceptionHandler} 统一转换成 ApiResponse，不直接返回堆栈。</p>
 */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}

