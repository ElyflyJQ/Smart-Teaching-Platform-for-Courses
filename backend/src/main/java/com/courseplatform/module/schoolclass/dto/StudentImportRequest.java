package com.courseplatform.module.schoolclass.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 批量导入并建立学生账号请求（成员 A）。
 *
 * <p>最多一次导入 200 条。每条独立事务：成功者返回默认初始密码，失败行返回原因，
 * 已成功的账号不会因其它行失败而回滚。</p>
 */
public record StudentImportRequest(
        @NotEmpty(message = "导入名单不能为空")
        @Size(max = 200, message = "单次最多导入200名学生")
        List<@Valid StudentImportItem> students
) {
}
