package com.transformer.graphrag.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.transformer.graphrag.model.entity.ChatHistory;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ChatHistoryMapper extends BaseMapper<ChatHistory> {

    @Select("""
            SELECT id, user_id, question, answer, create_time
            FROM chat_history
            WHERE user_id = #{userId}
            ORDER BY create_time DESC
            """)
    List<ChatHistory> selectByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT id, user_id, session_id, question, answer, create_time
            FROM chat_history
            WHERE user_id = #{userId}
              AND session_id = #{sessionId}
            ORDER BY create_time ASC, id ASC
            """)
    List<ChatHistory> selectBySessionId(@Param("userId") Long userId, @Param("sessionId") Long sessionId);

    @Select("""
            SELECT id, user_id, session_id, question, answer, create_time
            FROM chat_history
            WHERE user_id = #{userId}
              AND session_id IS NULL
            ORDER BY create_time ASC, id ASC
            """)
    List<ChatHistory> selectLegacyWithoutSession(@Param("userId") Long userId);

    @Delete("""
            DELETE FROM chat_history
            WHERE user_id = #{userId}
            """)
    int deleteByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT DATE_FORMAT(create_time, '%m-%d') AS date, COUNT(*) AS count
            FROM chat_history
            WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)
            GROUP BY DATE_FORMAT(create_time, '%m-%d')
            ORDER BY DATE_FORMAT(create_time, '%m-%d')
            """)
    List<Map<String, Object>> selectRecentTrend();

    @Select("""
            SELECT
              ch.id AS id,
              ch.user_id AS userId,
              su.username AS username,
              ch.question AS question,
              ch.answer AS answer,
              ch.create_time AS createTime
            FROM chat_history ch
            LEFT JOIN sys_user su ON su.id = ch.user_id
            ORDER BY ch.create_time DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<Map<String, Object>> selectAuditLogs(@Param("offset") long offset, @Param("limit") long limit);
}
