package com.courseplatform.module.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.course.entity.Course;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.context.annotation.Profile;

@Mapper
@Profile("!shell")
public interface CourseMapper extends BaseMapper<Course> {
}
