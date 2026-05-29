package com.transformer.graphrag.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.transformer.graphrag.auth.JwtInterceptor;
import com.transformer.graphrag.model.entity.ChatHistory;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import com.transformer.graphrag.user.service.ChatSessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class DataController {

    private final SysUserMapper sysUserMapper;
    private final ChatHistoryMapper chatHistoryMapper;
    private final ChatSessionService chatSessionService;
    private final ObjectMapper objectMapper;

    public DataController(SysUserMapper sysUserMapper,
                          ChatHistoryMapper chatHistoryMapper,
                          ChatSessionService chatSessionService,
                          ObjectMapper objectMapper) {
        this.sysUserMapper = sysUserMapper;
        this.chatHistoryMapper = chatHistoryMapper;
        this.chatSessionService = chatSessionService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/profile")
    public Map<String, Object> getProfile(HttpServletRequest request) {
        Long userId = getRequiredUserId(request);
        SysUser user = sysUserMapper.selectById(userId);

        return Map.of(
                "code", 200,
                "data", toUserProfileMap(userId, user),
                "msg", "success"
        );
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(HttpServletRequest request,
                                             @Valid @RequestBody UpdateProfileRequest body) {
        Long userId = getRequiredUserId(request);
        SysUser updating = SysUser.builder()
                .id(userId)
                .email(sanitizeNullable(body.email()))
                .phone(sanitizeNullable(body.phone()))
                .build();
        sysUserMapper.updateById(updating);

        SysUser latest = sysUserMapper.selectById(userId);
        return Map.of(
                "code", 200,
                "data", toUserProfileMap(userId, latest),
                "msg", "success"
        );
    }

    @GetMapping("/chat-history")
    public Map<String, Object> getChatHistory(HttpServletRequest request,
                                              @RequestParam(defaultValue = "10") int limit) {
        Long userId = getRequiredUserId(request);
        int safeLimit = Math.max(1, Math.min(limit, 30));
        chatSessionService.ensureLegacySessions(userId);
        List<ChatHistory> allRecords = chatHistoryMapper.selectByUserId(userId);
        List<Map<String, Object>> records = allRecords.stream()
                .limit(safeLimit)
                .map(this::toChatHistoryMap)
                .toList();

        return Map.of(
                "code", 200,
                "data", Map.of(
                        "limit", safeLimit,
                        "total", allRecords.size(),
                        "records", records
                ),
                "msg", "success"
        );
    }

    @GetMapping("/sessions")
    public Map<String, Object> getSessions(HttpServletRequest request) {
        Long userId = getRequiredUserId(request);
        List<Map<String, Object>> sessions = chatSessionService.getSessionList(userId);
        return Map.of(
                "code", 200,
                "data", Map.of(
                        "sessions", sessions,
                        "groups", chatSessionService.groupSessionsByDateTag(sessions)
                ),
                "msg", "success"
        );
    }

    @GetMapping("/sessions/{sessionId}")
    public Map<String, Object> getSessionDetail(HttpServletRequest request,
                                                @PathVariable String sessionId) {
        Long userId = getRequiredUserId(request);
        return Map.of(
                "code", 200,
                "data", chatSessionService.getSessionDetail(userId, Long.valueOf(sessionId)),
                "msg", "success"
        );
    }

    @PostMapping("/sessions")
    public Map<String, Object> createSession(HttpServletRequest request) {
        Long userId = getRequiredUserId(request);
        Long sessionId = chatSessionService.createSession(userId, "新对话");
        return Map.of(
                "code", 200,
                "data", Map.of("sessionId", String.valueOf(sessionId)),
                "msg", "success"
        );
    }

    @GetMapping("/export-chats")
    public void exportChats(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = getRequiredUserId(request);
        SysUser user = sysUserMapper.selectById(userId);
        var chatHistory = chatHistoryMapper.selectByUserId(userId);

        Map<String, Object> exportPayload = Map.of(
                "user", Map.of(
                        "userId", userId,
                        "username", user == null ? "" : safe(user.getUsername()),
                        "email", user == null ? "" : safe(user.getEmail()),
                        "phone", user == null ? "" : safe(user.getPhone()),
                        "status", user == null ? null : user.getStatus()
                ),
                "chatHistory", chatHistory.stream().map(this::toChatHistoryMap).toList(),
                "exportedAt", LocalDateTime.now().toString()
        );

        String jsonContent = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(exportPayload);

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader("Content-Disposition", "attachment; filename=transformer_diagnosis_history.json");
        response.getWriter().write(jsonContent);
        response.getWriter().flush();
    }

    @DeleteMapping("/clear-chats")
    public Map<String, Object> clearChats(HttpServletRequest request) {
        Long userId = getRequiredUserId(request);
        int deletedCount = chatHistoryMapper.deleteByUserId(userId);
        int deletedSessions = chatSessionService.clearUserSessions(userId);

        return Map.of(
                "code", 200,
                "data", Map.of(
                        "userId", userId,
                        "deletedCount", deletedCount,
                        "deletedSessions", deletedSessions
                ),
                "msg", "success"
        );
    }

    public record UpdateProfileRequest(
            @Email(message = "email format is invalid")
            String email,
            @Pattern(
                    regexp = "^$|^1\\d{10}$",
                    message = "phone format is invalid"
            )
            String phone
    ) {
    }

    private Long getRequiredUserId(HttpServletRequest request) {
        Object attribute = request.getAttribute(JwtInterceptor.REQUEST_USER_ID);
        return Long.valueOf(String.valueOf(attribute));
    }

    private Map<String, Object> toUserProfileMap(Long userId, SysUser user) {
        return Map.of(
                "userId", userId,
                "username", user == null ? "" : safe(user.getUsername()),
                "email", user == null ? "" : safe(user.getEmail()),
                "phone", user == null ? "" : safe(user.getPhone()),
                "role", user == null ? "USER" : safeRole(user.getRole()),
                "status", user == null ? null : user.getStatus()
        );
    }

    private Map<String, Object> toChatHistoryMap(ChatHistory history) {
        String answer = safe(history.getAnswer());
        return Map.of(
                "id", history.getId(),
                "userId", history.getUserId(),
                "question", safe(history.getQuestion()),
                "answer", answer,
                "answerPreview", buildAnswerPreview(answer),
                "answerMode", detectAnswerMode(answer),
                "createTime", history.getCreateTime() == null ? "" : history.getCreateTime().toString()
        );
    }

    private String detectAnswerMode(String answer) {
        if (answer == null || answer.isBlank()) {
            return "unknown";
        }
        if (answer.contains("### 【异常概括】")) {
            return "graph_rag";
        }
        if (answer.contains("以下回答未检索到图谱依据")) {
            return "graph_miss";
        }
        if (answer.contains("GraphRAG 变压器状态诊断助手") || answer.contains("变压器状态诊断助手")) {
            return "general";
        }
        return "general";
    }

    private String buildAnswerPreview(String answer) {
        if (answer == null || answer.isBlank()) {
            return "";
        }
        String normalized = answer
                .replace("\r", "")
                .replace("\n", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (normalized.length() <= 96) {
            return normalized;
        }
        return normalized.substring(0, 96) + "...";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String safeRole(String role) {
        return role == null || role.isBlank() ? "USER" : role;
    }

    private String sanitizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
