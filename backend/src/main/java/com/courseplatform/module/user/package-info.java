/**
 * 用户与认证模块（成员 A，已实现）。
 *
 * <p>功能：教师自助注册、教师/学生/管理员登录、JWT 签发、个人资料读取/修改、修改密码、
 * 教师选项查询、导入名单时创建学生账号、首次管理员引导。</p>
 *
 * <p>数据归属：sys_user。对其它模块通过 {@link com.courseplatform.module.user.api.UserAccountFacade}
 * 提供只读账号查询与学生创建端口，禁止其它模块直接访问 sys_user Mapper。</p>
 */
package com.courseplatform.module.user;

