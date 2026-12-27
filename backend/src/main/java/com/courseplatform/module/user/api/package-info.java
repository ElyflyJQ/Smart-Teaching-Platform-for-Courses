/**
 * user 模块对外只读/受控账号端口（成员 A）。
 *
 * <p>包含 UserAccountFacade、TeacherOption、UserAccountInfo、CreatedStudentAccount。
 * schoolclass 模块通过该包查找教师、按学号查学生、创建学生账号，不直接注入 UserMapper。</p>
 */
package com.courseplatform.module.user.api;

