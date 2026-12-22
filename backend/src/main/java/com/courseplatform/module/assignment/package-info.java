/**
 * 作业管理模块（成员 B 负责）。
 *
 * <p>作用：纵向承载该业务域从接口到数据库访问的完整实现。本包当前只有接口/控制器外壳。</p>
 * <p>功能范围：</p>
 * <ul>
 *       <li>教师创建作业：关联课程/班级、设置截止时间、填写作业要求</li>
 *       <li>作业列表按课程、班级、提交状态筛选，显示名称、截止时间、已提交/总人数</li>
 *       <li>学生查看并提交作业；提交形式、重交与迟交规则经老师确认后实现</li>
 *       <li>教师查看单个学生提交，打 0–100 分并填写评语；学生查看自己的成绩与反馈</li>
 * </ul>
 * <p>数据归属：assignment、assignment_class（按需）、assignment_submission。</p>
 * <p>依赖约定：依赖 user、schoolclass、course；ai 模块读取本模块题目做为解析上下文。</p>
 * <p>分层：controller（REST 入口）、service（业务与事务）、mapper（仅本模块表）、
 * entity（表映射）、dto（入参/出参）；跨模块只使用本模块 api 包暴露的只读接口。</p>
 */
package com.courseplatform.module.assignment;
