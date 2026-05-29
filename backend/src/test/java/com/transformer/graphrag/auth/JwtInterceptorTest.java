package com.transformer.graphrag.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtInterceptorTest {

    @Test
    void shouldReturnJsonWhenAuthorizationHeaderMissing() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        JwtInterceptor interceptor = new JwtInterceptor(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/user/export-chats");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString(StandardCharsets.UTF_8))
                .contains("\"code\":401")
                .contains("\u672a\u767b\u5f55\u6216\u767b\u5f55\u5df2\u8fc7\u671f");
    }

    @Test
    void shouldReturnJsonWhenNonAdminVisitsAdminApi() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        when(jwtUtil.validateToken("demo-token")).thenReturn(true);
        when(jwtUtil.getUserIdFromToken("demo-token")).thenReturn("1001");
        when(jwtUtil.getRoleFromToken("demo-token")).thenReturn("USER");

        JwtInterceptor interceptor = new JwtInterceptor(jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/dashboard/stats");
        request.addHeader("Authorization", "Bearer demo-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString(StandardCharsets.UTF_8))
                .contains("\"code\":403")
                .contains("\u5f53\u524d\u8d26\u53f7\u65e0\u7ba1\u7406\u5458\u6743\u9650");
    }
}
