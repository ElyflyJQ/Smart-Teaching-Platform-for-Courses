/**
 * 课程管理模块（成员 B 负责）。
 *
 * <p>作用：纵向承载该业务域从接口到数据库访问的完整实现。本包当前只有接口/控制器外壳。</p>
 * <p>功能范围：</p>
 * <ul>
 *       <li>课程列表按课程名搜索、删除/归档，返回状态等基础信息</li>
 *       <li>课程详情：大纲、授课教师、关联班级及历史作业/考试（跨模块数据由前端聚合读取）</li>
 *       <li>创建/编辑课程信息与富文本介绍；状态管理取值在实现前写入验收清单</li>
 *       <li>维护课程与班级关联；历史作业/考试只读查询分别来自 assignment / exam 模块</li>
 * </ul>
 * <p>数据归属：course、course_class。</p>
 * <p>依赖约定：依赖 user（授课教师）、schoolclass（班级校验与查询）。</p>
 * <p>分层：controller（REST 入口）、service（业务与事务）、mapper（仅本模块表）、
 * entity（表映射）、dto（入参/出参）；跨模块只使用本模块 api 包暴露的只读接口。</p>
 */
package com.courseplatform.module.course;
