package com.transformer.graphrag.user.service;

import com.transformer.graphrag.common.BusinessException;
import com.transformer.graphrag.model.entity.ChatHistory;
import com.transformer.graphrag.model.entity.ChatSession;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.ChatSessionMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatSessionServiceTest {

    @Test
    void shouldUpdatePlaceholderTitleWhenContinuingExistingSession() {
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService service = new ChatSessionService(chatSessionMapper, chatHistoryMapper);

        when(chatHistoryMapper.selectLegacyWithoutSession(1001L)).thenReturn(List.of());
        when(chatSessionMapper.selectBySessionId(2001L)).thenReturn(ChatSession.builder()
                .id(2001L)
                .userId(1001L)
                .title("新对话")
                .build());

        Long sessionId = service.ensureSessionForChat(1001L, 2001L, "主变压器油温升高时应关注什么");

        assertThat(sessionId).isEqualTo(2001L);
        verify(chatSessionMapper).updateTitle(2001L, "主变压器油温升高时应关注什么");
        verify(chatSessionMapper).touchSession(2001L);
    }

    @Test
    void shouldRejectSessionWhenUserDoesNotOwnIt() {
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService service = new ChatSessionService(chatSessionMapper, chatHistoryMapper);

        when(chatHistoryMapper.selectLegacyWithoutSession(1001L)).thenReturn(List.of());
        when(chatSessionMapper.selectBySessionId(2001L)).thenReturn(ChatSession.builder()
                .id(2001L)
                .userId(9999L)
                .title("其他人的会话")
                .build());

        assertThatThrownBy(() -> service.ensureSessionForChat(1001L, 2001L, "测试问题"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("无权访问");

        verify(chatSessionMapper, never()).touchSession(anyLong());
    }

    @Test
    void shouldRejectSessionDetailWhenUserDoesNotOwnIt() {
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService service = new ChatSessionService(chatSessionMapper, chatHistoryMapper);

        when(chatHistoryMapper.selectLegacyWithoutSession(1001L)).thenReturn(List.of());
        when(chatSessionMapper.selectBySessionId(2001L)).thenReturn(ChatSession.builder()
                .id(2001L)
                .userId(9999L)
                .title("其他人的会话")
                .build());

        assertThatThrownBy(() -> service.getSessionDetail(1001L, 2001L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("无权访问");
    }

    @Test
    void shouldBuildSessionDetailMessagesInOrder() {
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService service = new ChatSessionService(chatSessionMapper, chatHistoryMapper);

        when(chatHistoryMapper.selectLegacyWithoutSession(1001L)).thenReturn(List.of());
        when(chatSessionMapper.selectBySessionId(2001L)).thenReturn(ChatSession.builder()
                .id(2001L)
                .userId(1001L)
                .title("油温升高时应关注什么")
                .build());
        when(chatHistoryMapper.selectBySessionId(1001L, 2001L)).thenReturn(List.of(
                ChatHistory.builder()
                        .id(11L)
                        .userId(1001L)
                        .sessionId(2001L)
                        .question("油温升高时应关注什么")
                        .answer("建议检查负荷与冷却系统。")
                        .createTime(LocalDateTime.of(2026, 5, 21, 10, 0))
                        .build()
        ));

        Map<String, Object> detail = service.getSessionDetail(1001L, 2001L);

        assertThat(detail).containsEntry("id", "2001");
        assertThat(detail).containsEntry("title", "油温升高时应关注什么");
        List<?> messages = (List<?>) detail.get("messages");
        assertThat(messages).hasSize(2);
        assertThat(((Map<?, ?>) messages.get(0)).get("role")).isEqualTo("user");
        assertThat(((Map<?, ?>) messages.get(1)).get("role")).isEqualTo("assistant");
    }
}
