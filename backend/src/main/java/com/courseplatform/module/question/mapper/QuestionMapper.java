package com.courseplatform.module.question.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.question.entity.Question;
import org.apache.ibatis.annotations.Mapper;

/**
 * question 数据访问接口（成员 C）。
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {
}
