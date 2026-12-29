package com.courseplatform.module.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 管理员启用/停用账号请求（成员 A）。
 *
 * @param status 1=启用，0=停用；管理员账号不允许通过此接口停用
 */
public record UpdateUserStatusRequest(
        @NotNull(message = "请指定账号状态")
        @Min(value = 0, message = "账号状态只能为0或1")
        @Max(value = 1, message = "账号状态只能为0或1")
        Integer status
) {
}

