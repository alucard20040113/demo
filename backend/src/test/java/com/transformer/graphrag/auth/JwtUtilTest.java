package com.transformer.graphrag.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    @Test
    void shouldGenerateAndParseUserIdAndRole() {
        JwtUtil jwtUtil = new JwtUtil("test-secret-key-test-secret-key-123456", 3600000L);

        String token = jwtUtil.generateToken("user-1001", "ADMIN");
        String userId = jwtUtil.getUserIdFromToken(token);
        String role = jwtUtil.getRoleFromToken(token);

        assertThat(token).isNotBlank();
        assertThat(userId).isEqualTo("user-1001");
        assertThat(role).isEqualTo("ADMIN");
    }
}
