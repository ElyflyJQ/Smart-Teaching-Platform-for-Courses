/**
 * 课程知识图谱模块（成员 D 负责）。
 *
 * <p>作用：纵向承载该业务域从接口到数据库访问的完整实现。本包当前只有接口/控制器外壳。</p>
 * <p>功能范围：</p>
 * <ul>
 *       <li>课程知识图谱列表按章显示知识点；章节/知识点编辑、详情、搜索</li>
 *       <li>统一知识点关联接口：业务类型 + 业务 ID + 知识点 ID，供作业、题目、实验接入</li>
 *       <li>向 B/C 提供统一“知识点选择器/展示组件”所需接口，不要求他们修改知识图谱表</li>
 *       <li>关系先使用 MySQL 关系表实现，不引入 Neo4j；可视化图形为可选扩展</li>
 * </ul>
 * <p>数据归属：knowledge_chapter、knowledge_point、knowledge_link。</p>
 * <p>依赖约定：依赖 user、course；knowledge_link 对其它业务使用 biz_type + biz_id，避免循环依赖。</p>
 * <p>分层：controller（REST 入口）、service（业务与事务）、mapper（仅本模块表）、
 * entity（表映射）、dto（入参/出参）；跨模块只使用本模块 api 包暴露的只读接口。</p>
 */
package com.courseplatform.module.knowledge;
