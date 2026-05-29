package com.transformer.graphrag.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.transformer.graphrag.auth.JwtInterceptor;
import com.transformer.graphrag.model.entity.ChatHistory;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import com.transformer.graphrag.user.service.ChatSessionService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataControllerTest {

    @Test
    void shouldExportUserChatHistoryAsDownloadableJsonFile() throws Exception {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

        when(sysUserMapper.selectById(1001L)).thenReturn(SysUser.builder()
                .id(1001L)
                .username("rookie")
                .email("rookie@example.com")
                .phone("13800001234")
                .status(1)
                .build());
        when(chatHistoryMapper.selectByUserId(1001L)).thenReturn(List.of(
                ChatHistory.builder()
                        .id(1L)
                        .userId(1001L)
                        .question("主变压器出现油温升高时应关注哪些问题")
                        .answer("建议先检查负荷与冷却系统。")
                        .createTime(LocalDateTime.of(2026, 5, 21, 17, 0))
                        .build()
        ));

        DataController controller = new DataController(sysUserMapper, chatHistoryMapper, chatSessionService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtInterceptor.REQUEST_USER_ID, "1001");
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.exportChats(request, response);

        assertThat(response.getHeader("Content-Disposition"))
                .contains("transformer_diagnosis_history.json");
        assertThat(response.getContentAsString())
                .contains("rookie")
                .contains("主变压器出现油温升高时应关注哪些问题")
                .contains("建议先检查负荷与冷却系统。");

        verify(sysUserMapper).selectById(1001L);
        verify(chatHistoryMapper).selectByUserId(1001L);
    }

    @Test
    void shouldDeleteChatHistoryByUserId() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

        when(chatHistoryMapper.deleteByUserId(1001L)).thenReturn(2);

        DataController controller = new DataController(sysUserMapper, chatHistoryMapper, chatSessionService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtInterceptor.REQUEST_USER_ID, "1001");

        Map<String, Object> response = controller.clearChats(request);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("deletedCount", 2);
        assertThat(data).containsEntry("deletedSessions", 0);

        verify(chatHistoryMapper).deleteByUserId(1001L);
        verify(chatSessionService).clearUserSessions(1001L);
    }

    @Test
    void shouldReturnCurrentUserProfile() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

        when(sysUserMapper.selectById(1001L)).thenReturn(SysUser.builder()
                .id(1001L)
                .username("rookie")
                .email(null)
                .phone("13800001234")
                .role("USER")
                .status(1)
                .build());

        DataController controller = new DataController(sysUserMapper, chatHistoryMapper, chatSessionService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtInterceptor.REQUEST_USER_ID, "1001");

        Map<String, Object> response = controller.getProfile(request);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("username", "rookie");
        assertThat(data).containsEntry("role", "USER");
        assertThat(data).containsEntry("phone", "13800001234");
        assertThat(data).containsEntry("email", "");
    }

    @Test
    void shouldReturnRecentChatHistoryForCurrentUser() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

        when(chatHistoryMapper.selectByUserId(1001L)).thenReturn(List.of(
                ChatHistory.builder()
                        .id(11L)
                        .userId(1001L)
                        .question("油温升高时应关注什么问题")
                        .answer("建议检查负荷与冷却系统。")
                        .createTime(LocalDateTime.of(2026, 5, 21, 14, 8))
                        .build(),
                ChatHistory.builder()
                        .id(10L)
                        .userId(1001L)
                        .question("套管局放信号增强但外观正常时是否需要停电")
                        .answer("建议先补做局放与介损试验。")
                        .createTime(LocalDateTime.of(2026, 5, 20, 16, 55))
                        .build()
        ));

        DataController controller = new DataController(sysUserMapper, chatHistoryMapper, chatSessionService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtInterceptor.REQUEST_USER_ID, "1001");

        Map<String, Object> response = controller.getChatHistory(request, 5);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("limit", 5);
        assertThat(data).containsEntry("total", 2);
        assertThat((List<?>) data.get("records")).hasSize(2);
        Map<String, Object> firstRecord = (Map<String, Object>) ((List<?>) data.get("records")).get(0);
        assertThat(firstRecord).containsKeys("answerPreview", "answerMode");
    }

    @Test
    void shouldUpdateCurrentUserProfile() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

        when(sysUserMapper.updateById(any(SysUser.class))).thenReturn(1);
        when(sysUserMapper.selectById(1001L)).thenReturn(SysUser.builder()
                .id(1001L)
                .username("rookie")
                .email("rookie@example.com")
                .phone("13900008888")
                .role("USER")
                .status(1)
                .build());

        DataController controller = new DataController(sysUserMapper, chatHistoryMapper, chatSessionService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtInterceptor.REQUEST_USER_ID, "1001");

        Map<String, Object> response = controller.updateProfile(
                request,
                new DataController.UpdateProfileRequest("rookie@example.com", "13900008888")
        );

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("email", "rookie@example.com");
        assertThat(data).containsEntry("phone", "13900008888");

        verify(sysUserMapper).updateById(any(SysUser.class));
    }

    @Test
    void shouldReturnSessionListAndSessionDetail() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

        when(chatSessionService.getSessionList(1001L)).thenReturn(List.of(
                Map.of("id", "2001", "title", "主变压器出现油温升高时应关注哪些问题", "dateTag", "今天", "updateTime", "2026-05-22T10:00:00")
        ));
        when(chatSessionService.groupSessionsByDateTag(any())).thenReturn(Map.of(
                "今天", List.of(Map.of("id", "2001", "title", "主变压器出现油温升高时应关注哪些问题"))
        ));
        when(chatSessionService.getSessionDetail(1001L, 2001L)).thenReturn(Map.of(
                "id", "2001",
                "title", "主变压器出现油温升高时应关注哪些问题",
                "messages", List.of(
                        Map.of("id", "q-1", "role", "user", "content", "主变压器出现油温升高时应关注哪些问题"),
                        Map.of("id", "a-1", "role", "assistant", "content", "请优先检查负荷与冷却系统。")
                )
        ));

        DataController controller = new DataController(sysUserMapper, chatHistoryMapper, chatSessionService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtInterceptor.REQUEST_USER_ID, "1001");

        Map<String, Object> sessionsResponse = controller.getSessions(request);
        Map<String, Object> sessionDetailResponse = controller.getSessionDetail(request, "2001");

        assertThat(sessionsResponse).containsEntry("code", 200);
        assertThat(sessionDetailResponse).containsEntry("code", 200);
        assertThat(((Map<?, ?>) sessionsResponse.get("data")).get("sessions")).isInstanceOf(List.class);
        assertThat(((Map<?, ?>) sessionDetailResponse.get("data")).get("messages")).isInstanceOf(List.class);
    }
}
