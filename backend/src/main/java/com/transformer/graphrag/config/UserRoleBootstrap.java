package com.transformer.graphrag.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class UserRoleBootstrap {

    private static final long ADMIN_USER_ID = 900000000000000001L;
    private static final long ROOKIE_USER_ID = 900000000000000002L;
    private static final String DEFAULT_PASSWORD = "123456";

    @Bean
    public ApplicationRunner userRoleBootstrapRunner(JdbcTemplate jdbcTemplate) {
        return args -> {
            if (!hasRoleColumn(jdbcTemplate)) {
                jdbcTemplate.execute("""
                        ALTER TABLE sys_user
                        ADD COLUMN role VARCHAR(32) NOT NULL DEFAULT 'USER'
                        COMMENT 'USER normal user, ADMIN administrator'
                        """);
            }

            jdbcTemplate.update("""
                    UPDATE sys_user
                    SET role = 'USER'
                    WHERE role IS NULL OR role = ''
                    """);

            jdbcTemplate.update("""
                    INSERT INTO sys_user (id, username, password, email, phone, status, role)
                    SELECT ?, ?, ?, NULL, NULL, 1, 'ADMIN'
                    WHERE NOT EXISTS (
                        SELECT 1 FROM sys_user WHERE username = ?
                    )
                    """,
                    ADMIN_USER_ID,
                    "admin",
                    DEFAULT_PASSWORD,
                    "admin"
            );

            jdbcTemplate.update("""
                    INSERT INTO sys_user (id, username, password, email, phone, status, role)
                    SELECT ?, ?, ?, NULL, NULL, 1, 'ADMIN'
                    WHERE NOT EXISTS (
                        SELECT 1 FROM sys_user WHERE username = ?
                    )
                    """,
                    ROOKIE_USER_ID,
                    "rookie",
                    DEFAULT_PASSWORD,
                    "rookie"
            );

        };
    }

    private boolean hasRoleColumn(JdbcTemplate jdbcTemplate) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_user'
                  AND COLUMN_NAME = 'role'
                """, Integer.class);
        return count != null && count > 0;
    }
}
