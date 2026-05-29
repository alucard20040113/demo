package com.transformer.graphrag.user.service;

import com.transformer.graphrag.model.entity.ChatHistory;
import com.transformer.graphrag.model.entity.ChatSession;
import com.transformer.graphrag.common.BusinessException;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.ChatSessionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ChatSessionService {

    private static final DateTimeFormatter MONTH_TAG_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ChatSessionMapper chatSessionMapper;
    private final ChatHistoryMapper chatHistoryMapper;

    public ChatSessionService(ChatSessionMapper chatSessionMapper,
                              ChatHistoryMapper chatHistoryMapper) {
        this.chatSessionMapper = chatSessionMapper;
        this.chatHistoryMapper = chatHistoryMapper;
    }

    @Transactional
    public Long createSession(Long userId, String title) {
        String resolvedTitle = StringUtils.hasText(title) ? title.trim() : "新对话";
        ChatSession session = ChatSession.builder()
                .userId(userId)
                .title(resolvedTitle)
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();
        chatSessionMapper.insert(session);
        return session.getId();
    }

    @Transactional
    public void ensureLegacySessions(Long userId) {
        List<ChatHistory> legacyRecords = chatHistoryMapper.selectLegacyWithoutSession(userId);
        for (ChatHistory history : legacyRecords) {
            Long sessionId = createSession(userId, history.getQuestion());
            history.setSessionId(sessionId);
            chatHistoryMapper.updateById(history);
        }
    }

    @Transactional
    public Long ensureSessionForChat(Long userId, Long sessionId, String firstQuestion) {
        ensureLegacySessions(userId);
        if (sessionId != null) {
            ChatSession existedSession = chatSessionMapper.selectBySessionId(sessionId);
            if (existedSession == null || !userId.equals(existedSession.getUserId())) {
                throw new BusinessException("当前会话不存在或无权访问");
            }
            if ("新对话".equals(existedSession.getTitle()) && StringUtils.hasText(firstQuestion)) {
                chatSessionMapper.updateTitle(sessionId, firstQuestion.trim());
            }
            chatSessionMapper.touchSession(sessionId);
            return sessionId;
        }
        return createSession(userId, firstQuestion);
    }

    @Transactional
    public List<Map<String, Object>> getSessionList(Long userId) {
        ensureLegacySessions(userId);
        List<ChatSession> sessions = chatSessionMapper.selectByUserId(userId);
        List<Map<String, Object>> results = new ArrayList<>();
        for (ChatSession session : sessions) {
            results.add(Map.of(
                    "id", String.valueOf(session.getId()),
                    "title", safeTitle(session.getTitle()),
                    "dateTag", resolveDateTag(session.getUpdateTime()),
                    "updateTime", session.getUpdateTime() == null ? "" : session.getUpdateTime().toString()
            ));
        }
        return results;
    }

    @Transactional
    public Map<String, Object> getSessionDetail(Long userId, Long sessionId) {
        ensureLegacySessions(userId);
        ChatSession session = chatSessionMapper.selectBySessionId(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BusinessException("当前会话不存在或无权访问");
        }
        List<ChatHistory> records = chatHistoryMapper.selectBySessionId(userId, sessionId);
        List<Map<String, Object>> messages = new ArrayList<>();
        String title = safeTitle(session.getTitle());

        for (ChatHistory record : records) {
            messages.add(Map.of(
                    "id", "q-" + record.getId(),
                    "role", "user",
                    "content", safeText(record.getQuestion()),
                    "createTime", record.getCreateTime() == null ? "" : record.getCreateTime().toString()
            ));
            messages.add(Map.of(
                    "id", "a-" + record.getId(),
                    "role", "assistant",
                    "content", safeText(record.getAnswer()),
                    "createTime", record.getCreateTime() == null ? "" : record.getCreateTime().toString()
            ));
        }

        return Map.of(
                "id", String.valueOf(sessionId),
                "title", safeTitle(title),
                "messages", messages
        );
    }

    @Transactional
    public int clearUserSessions(Long userId) {
        ensureLegacySessions(userId);
        return chatSessionMapper.deleteByUserId(userId);
    }

    public Map<String, List<Map<String, Object>>> groupSessionsByDateTag(List<Map<String, Object>> sessions) {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> session : sessions) {
            String dateTag = String.valueOf(session.getOrDefault("dateTag", "更早"));
            grouped.computeIfAbsent(dateTag, key -> new ArrayList<>()).add(session);
        }
        return grouped;
    }

    private String resolveDateTag(LocalDateTime time) {
        if (time == null) {
            return "更早";
        }
        LocalDate date = time.toLocalDate();
        LocalDate today = LocalDate.now();
        if (date.equals(today)) {
            return "今天";
        }
        if (date.equals(today.minusDays(1))) {
            return "昨天";
        }
        return YearMonth.from(date).format(MONTH_TAG_FORMATTER);
    }

    private String safeTitle(String title) {
        if (!StringUtils.hasText(title)) {
            return "新对话";
        }
        return title.trim();
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }
}
