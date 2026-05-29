package com.transformer.graphrag.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserRoleBootstrapTest {

    @Test
    void shouldSeedAdminAndRookieAccountsWithoutOverwritingExistingDatabaseRoles() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject(any(String.class), eq(Integer.class))).thenReturn(1);

        UserRoleBootstrap bootstrap = new UserRoleBootstrap();
        ApplicationRunner runner = bootstrap.userRoleBootstrapRunner(jdbcTemplate);

        runner.run(null);

        verify(jdbcTemplate).update(
                """
                    INSERT INTO sys_user (id, username, password, email, phone, status, role)
                    SELECT ?, ?, ?, NULL, NULL, 1, 'ADMIN'
                    WHERE NOT EXISTS (
                        SELECT 1 FROM sys_user WHERE username = ?
                    )
                    """,
                900000000000000001L,
                "admin",
                "123456",
                "admin"
        );

        verify(jdbcTemplate).update(
                """
                    INSERT INTO sys_user (id, username, password, email, phone, status, role)
                    SELECT ?, ?, ?, NULL, NULL, 1, 'ADMIN'
                    WHERE NOT EXISTS (
                        SELECT 1 FROM sys_user WHERE username = ?
                    )
                    """,
                900000000000000002L,
                "rookie",
                "123456",
                "rookie"
        );

        verify(jdbcTemplate, never()).update(
                """
                    UPDATE sys_user
                    SET password = ?, status = 1, role = 'ADMIN'
                    WHERE username = 'rookie'
                    """,
                "123456"
        );

        verify(jdbcTemplate, never()).update(
                """
                    UPDATE sys_user
                    SET password = ?, status = 1, role = 'ADMIN'
                    WHERE username = 'admin'
                    """,
                "123456"
        );
    }
}
