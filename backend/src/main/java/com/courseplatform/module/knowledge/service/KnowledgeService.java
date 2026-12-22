package com.courseplatform.module.knowledge.service;

/**
 * 课程知识图谱业务服务外壳（成员 D 负责）。
 *
 * <p>作用：定义 Controller 与 Mapper 之间的业务边界。当前仅保留接口和职责说明，
 * 不含任何实现；进入开发后新增 KnowledgeServiceImpl（或按需拆分多个应用服务）。</p>
 *
 * <p>本模块范围：分章知识点、章节与知识点编辑、搜索，以及作业/题目/实验的知识关联。</p>
 *
 * <p>实现要求：事务边界放在 service；校验数据归属和角色；跨模块只调用对方 api 包；
 * 抛出 BusinessException 表达可预期错误。</p>
 */
public interface KnowledgeService {
    // TODO(D): 需求确认后在此声明业务方法，并新增实现类。
    // TODO(D): 方法签名、DTO 字段和状态枚举必须与该模块验收清单一致。
}
