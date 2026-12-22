/**
 * 题型和题库管理模块（成员 C 负责）。
 *
 * <p>作用：纵向承载该业务域从接口到数据库访问的完整实现。本包当前只有接口/控制器外壳。</p>
 * <p>功能范围：</p>
 * <ul>
 *       <li>课程下的题型列表、题型下属题库列表</li>
 *       <li>添加/编辑题目：选择题型，录入题干、选项（客观题）、答案、解析、难度</li>
 *       <li>题目批量操作页：批量移动、删除等具体动作由 C 在需求确认后列清单实现</li>
 *       <li>为考试模块提供题目与题型的只读查询接口；其它模块不直接访问题库表</li>
 * </ul>
 * <p>数据归属：question_type、question_bank、question。</p>
 * <p>依赖约定：依赖 user、course；exam 模块依赖本模块的只读接口。</p>
 * <p>分层：controller（REST 入口）、service（业务与事务）、mapper（仅本模块表）、
 * entity（表映射）、dto（入参/出参）；跨模块只使用本模块 api 包暴露的只读接口。</p>
 */
package com.courseplatform.module.question;
