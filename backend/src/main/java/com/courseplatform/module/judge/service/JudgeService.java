package com.courseplatform.module.judge.service;

/**
 * 在线评测执行器业务服务外壳（成员 D 负责）。
 *
 * <p>作用：定义 Controller 与 Mapper 之间的业务边界。当前仅保留接口和职责说明，
 * 不含任何实现；进入开发后新增 JudgeServiceImpl（或按需拆分多个应用服务）。</p>
 *
 * <p>本模块范围：评测任务状态、受限本地子进程执行及结果回写。</p>
 *
 * <p>实现要求：事务边界放在 service；校验数据归属和角色；跨模块只调用对方 api 包；
 * 抛出 BusinessException 表达可预期错误。</p>
 */
public interface JudgeService {
    // TODO(D): 需求确认后在此声明业务方法，并新增实现类。
    // TODO(D): 方法签名、DTO 字段和状态枚举必须与该模块验收清单一致。
}
