package com.courseplatform.module.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * sys_user 数据访问接口（成员 A）。
 *
 * <p>作用：提供账号的基础增删改查与条件查询，业务规则统一放在 UserServiceImpl。</p>
 */
@Mapper
public interface UserMapper extends BaseMapper<SysUser> {
}

