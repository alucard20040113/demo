package com.transformer.graphrag.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.transformer.graphrag.model.entity.ChatSession;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {

    @Select("""
            SELECT id, user_id, title, create_time, update_time
            FROM chat_session
            WHERE user_id = #{userId}
            ORDER BY update_time DESC, create_time DESC
            """)
    List<ChatSession> selectByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT id, user_id, title, create_time, update_time
            FROM chat_session
            WHERE id = #{sessionId}
            LIMIT 1
            """)
    ChatSession selectBySessionId(@Param("sessionId") Long sessionId);

    @Update("""
            UPDATE chat_session
            SET update_time = CURRENT_TIMESTAMP
            WHERE id = #{sessionId}
            """)
    int touchSession(@Param("sessionId") Long sessionId);

    @Update("""
            UPDATE chat_session
            SET title = #{title},
                update_time = CURRENT_TIMESTAMP
            WHERE id = #{sessionId}
            """)
    int updateTitle(@Param("sessionId") Long sessionId, @Param("title") String title);

    @Delete("""
            DELETE FROM chat_session
            WHERE user_id = #{userId}
            """)
    int deleteByUserId(@Param("userId") Long userId);
}
