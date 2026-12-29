package com.courseplatform.module.user.api;

import java.util.List;

/**
 * 用户模块对外提供的账号端口（成员 A 实现，schoolclass 模块使用）。
 *
 * <p>作用：把账号创建、学号查询和教师查询封装在 user 模块内部，
 * 其它模块无需也不允许直接操作 sys_user 表。</p>
 */
public interface UserAccountFacade {

    /** 返回所有启用中的教师账号，供创建班级时选择班主任。 */
    List<TeacherOption> listEnabledTeachers();

    /** 按主键查询账号快照；不存在返回 null。 */
    UserAccountInfo findUserById(Long userId);

    /** 按学号查找启用中的学生账号；不存在或禁用时抛出 BusinessException。 */
    UserAccountInfo requireEnabledStudentByStudentNo(String studentNo);

    /** 核对指定账号是启用中的教师；不满足时抛出 BusinessException。 */
    UserAccountInfo requireEnabledTeacher(Long teacherId);

    /**
     * 用学号作为登录用户名新建一个启用状态的学生账号，初始密码为默认值 123456。
     * 只创建账号，不负责加入班级；调用方在同一事务中维护 class_student。
     */
    CreatedStudentAccount createStudentAccount(String studentNo, String realName);
}
