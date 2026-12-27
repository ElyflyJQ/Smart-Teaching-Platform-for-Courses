package com.courseplatform.module.schoolclass.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.schoolclass.entity.SchoolClass;
import org.apache.ibatis.annotations.Mapper;

/**
 * school_class 数据访问接口（成员 A）。
 *
 * <p>作用：班级基础 CRUD 与条件查询；学生人数、班主任名称由 Service 聚合。</p>
 */
@Mapper
public interface SchoolClassMapper extends BaseMapper<SchoolClass> {
}

