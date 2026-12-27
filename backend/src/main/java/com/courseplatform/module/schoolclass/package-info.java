/**
 * 班级与学生管理模块（成员 A，已实现）。
 *
 * <p>功能：班级分组列表/筛选、创建且关联班主任、详情与学生名单、按学号添加/移除学生、
 * 粘贴名单批量创建学生账号（默认初始密码 123456）、逐行返回成功/失败与初始密码。</p>
 *
 * <p>数据归属：school_class、class_student。班主任/学生账号信息通过用户模块
 * UserAccountFacade 读取或创建；课程关联表归 B，不在本模块范围。</p>
 */
package com.courseplatform.module.schoolclass;
