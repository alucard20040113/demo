package com.transformer.graphrag.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    public static final String REQUEST_USER_ID = "userId";
    public static final String REQUEST_USER_ROLE = "userRole";
    private static final String ROLE_ADMIN = "ADMIN";

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String authorization = request.getHeader("Authorization");

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            writeJsonError(
                    response,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "\u672a\u767b\u5f55\u6216\u767b\u5f55\u5df2\u8fc7\u671f\uff0c\u8bf7\u5148\u767b\u5f55"
            );
            return false;
        }

        String token = authorization.substring(7);

        try {
            jwtUtil.validateToken(token);
            String userId = jwtUtil.getUserIdFromToken(token);
            String role = jwtUtil.getRoleFromToken(token);
            request.setAttribute(REQUEST_USER_ID, userId);
            request.setAttribute(REQUEST_USER_ROLE, role);

            if (request.getRequestURI().startsWith("/api/admin/") && !ROLE_ADMIN.equalsIgnoreCase(role)) {
                writeJsonError(
                        response,
                        HttpServletResponse.SC_FORBIDDEN,
                        "\u5f53\u524d\u8d26\u53f7\u65e0\u7ba1\u7406\u5458\u6743\u9650\uff0c\u8bf7\u4f7f\u7528\u7ba1\u7406\u5458\u5165\u53e3\u8d26\u53f7\u767b\u5f55"
                );
                return false;
            }
            return true;
        } catch (Exception ex) {
            writeJsonError(
                    response,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "\u767b\u5f55\u51ed\u8bc1\u65e0\u6548\u6216\u5df2\u8fc7\u671f\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55"
            );
            return false;
        }
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }

        response.resetBuffer();
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"code":%d,"msg":"%s","data":null}
                """.formatted(status, escapeJson(message)).trim());
        response.getWriter().flush();
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
