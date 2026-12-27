package com.courseplatform.module.schoolclass.dto;

import java.util.List;

/**
 * 批量导入结果汇总（成员 A）。
 *
 * <p>成功行返回账号与一次性密码；失败行返回原因，教师可修正后只重新导入失败行。</p>
 */
public record StudentImportResponse(
        int total,
        int successCount,
        int failureCount,
        List<StudentImportSuccess> successes,
        List<StudentImportFailure> failures
) {
}

