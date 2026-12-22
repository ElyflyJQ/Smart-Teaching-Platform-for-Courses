package com.courseplatform.module.question.service;

/**
 * 题型和题库管理业务服务外壳（成员 C 负责）。
 *
 * <p>作用：定义 Controller 与 Mapper 之间的业务边界。当前仅保留接口和职责说明，
 * 不含任何实现；进入开发后新增 QuestionServiceImpl（或按需拆分多个应用服务）。</p>
 *
 * <p>本模块范围：课程题型、题库、题目录入编辑及批量操作。</p>
 *
 * <p>实现要求：事务边界放在 service；校验数据归属和角色；跨模块只调用对方 api 包；
 * 抛出 BusinessException 表达可预期错误。</p>
 */
public interface QuestionService {
    // TODO(C): 需求确认后在此声明业务方法，并新增实现类。
    // TODO(C): 方法签名、DTO 字段和状态枚举必须与该模块验收清单一致。
}
