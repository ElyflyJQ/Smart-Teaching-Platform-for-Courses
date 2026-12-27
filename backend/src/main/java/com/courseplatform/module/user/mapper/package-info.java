/**
 * 用户持久层（成员 A）。
 *
 * <p>UserMapper 继承 MyBatis-Plus BaseMapper&lt;SysUser&gt;，仅访问 sys_user。
 * 复杂业务校验、BCrypt、事务均在 UserServiceImpl，不放在 Mapper。</p>
 */
package com.courseplatform.module.user.mapper;

