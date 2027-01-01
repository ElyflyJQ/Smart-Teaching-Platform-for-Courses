package com.courseplatform.module.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.ai.entity.AiConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.context.annotation.Profile;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
@Profile("!shell")
public interface AiConversationMapper extends BaseMapper<AiConversation> {
    @Select("SELECT * FROM ai_conversation WHERE id = #{id} AND user_id = #{userId}")
    AiConversation findOwned(@Param("id") long id, @Param("userId") long userId);

    @Select("SELECT COUNT(*) FROM ai_conversation WHERE user_id = #{userId}")
    long countOwned(@Param("userId") long userId);

    @Select("""
            SELECT * FROM ai_conversation WHERE user_id = #{userId}
            ORDER BY updated_at DESC, id DESC LIMIT #{size} OFFSET #{offset}
            """)
    List<AiConversation> listOwned(@Param("userId") long userId, @Param("offset") long offset,
                                   @Param("size") long size);

    // 模型调用结束才占用写锁；版本变化表示回复基于旧历史。
    @Update("""
            UPDATE ai_conversation SET revision = revision + 1, updated_at = #{now}
            WHERE id = #{id} AND user_id = #{userId} AND revision = #{revision}
            """)
    int advance(@Param("id") long id, @Param("userId") long userId, @Param("revision") long revision,
                @Param("now") LocalDateTime now);
}
