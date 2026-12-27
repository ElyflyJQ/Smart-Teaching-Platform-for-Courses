package com.courseplatform.module.schoolclass.dto;

/**
 * 批量导入失败明细（成员 A）。
 *
 * @param studentNo 原始学号
 * @param realName  原始姓名
 * @param reason    面向教师的失败原因，不包含数据库堆栈
 */
public record StudentImportFailure(String studentNo, String realName, String reason) {
}

