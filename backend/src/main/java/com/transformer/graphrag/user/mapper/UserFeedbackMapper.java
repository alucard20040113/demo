package com.transformer.graphrag.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.transformer.graphrag.model.entity.UserFeedback;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserFeedbackMapper extends BaseMapper<UserFeedback> {

    @Select("""
            SELECT
              id,
              user_id AS userId,
              username,
              feedback_type AS feedbackType,
              content,
              contact,
              create_time AS createTime
            FROM user_feedback
            ORDER BY create_time DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<Map<String, Object>> selectFeedbackPage(@Param("offset") long offset, @Param("limit") long limit);
}
