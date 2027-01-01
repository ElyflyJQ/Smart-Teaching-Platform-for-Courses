package com.courseplatform.module.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseplatform.module.ai.entity.AiMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.context.annotation.Profile;

import java.util.List;

@Mapper
@Profile("!shell")
public interface AiMessageMapper extends BaseMapper<AiMessage> {
    // 查询条件同时约束会话和所有者，不读取无需返回的作业快照。
    @Select("""
            SELECT m.id, m.role, m.content, m.created_at
            FROM ai_message m JOIN ai_conversation c ON c.id = m.conversation_id
            WHERE c.id = #{id} AND c.user_id = #{userId} ORDER BY m.id
            """)
    List<AiMessage> listOwned(@Param("id") long id, @Param("userId") long userId);

    @Select("""
            SELECT m.id, m.role, m.content FROM ai_message m JOIN ai_conversation c ON c.id = m.conversation_id
            WHERE c.id = #{id} AND c.user_id = #{userId} ORDER BY m.id DESC LIMIT #{limit}
            """)
    List<AiMessage> recentOwned(@Param("id") long id, @Param("userId") long userId, @Param("limit") int limit);
}
