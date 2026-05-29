package com.transformer.graphrag.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Slf4j
@Configuration
public class ChatSchemaBootstrap {

    @Bean
    public ApplicationRunner chatSchemaBootstrapRunner(JdbcTemplate jdbcTemplate) {
        return args -> {
            if (!hasColumn(jdbcTemplate, "chat_history", "session_id")) {
                log.info("检测到 chat_history.session_id 缺失，开始补充会话字段。");
                jdbcTemplate.execute("""
                        ALTER TABLE chat_history
                        ADD COLUMN session_id BIGINT DEFAULT NULL COMMENT 'Related session id'
                        """);
            }

            if (!hasIndex(jdbcTemplate, "chat_history", "idx_chat_history_session_id")) {
                log.info("检测到 chat_history.session_id 索引缺失，开始补充索引。");
                jdbcTemplate.execute("""
                        ALTER TABLE chat_history
                        ADD KEY idx_chat_history_session_id (session_id)
                        """);
            }
        };
    }

    private boolean hasColumn(JdbcTemplate jdbcTemplate, String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = ?
                  AND COLUMN_NAME = ?
                """, Integer.class, tableName, columnName);
        return count != null && count > 0;
    }

    private boolean hasIndex(JdbcTemplate jdbcTemplate, String tableName, String indexName) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = ?
                  AND INDEX_NAME = ?
                """, Integer.class, tableName, indexName);
        return count != null && count > 0;
    }
}
