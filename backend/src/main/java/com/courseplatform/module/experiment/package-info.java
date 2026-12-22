/**
 * 实验与执行评测管理模块（成员 D 负责）。
 *
 * <p>作用：纵向承载该业务域从接口到数据库访问的完整实现。本包当前只有接口/控制器外壳。</p>
 * <p>功能范围：</p>
 * <ul>
 *       <li>实验列表、创建、详情；实验与课程/知识点关联</li>
 *       <li>学生代码输入页（Monaco Editor），提交后写入 experiment_submission</li>
 *       <li>为每个提交创建 judge_task 并异步执行；结果页展示编译/运行输出、用例通过情况与得分</li>
 *       <li>首期只支持一种提交语言（暂建议 Python 3，最终口径由老师确认）；测试用例由 D 设计最小配置</li>
 * </ul>
 * <p>数据归属：experiment、experiment_test_case、experiment_submission。</p>
 * <p>依赖约定：依赖 user、course、judge；知识点关联由 knowledge 模块接口及前端组件提供。</p>
 * <p>分层：controller（REST 入口）、service（业务与事务）、mapper（仅本模块表）、
 * entity（表映射）、dto（入参/出参）；跨模块只使用本模块 api 包暴露的只读接口。</p>
 */
package com.courseplatform.module.experiment;
