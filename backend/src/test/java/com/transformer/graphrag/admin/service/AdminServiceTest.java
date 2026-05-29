package com.transformer.graphrag.admin.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.transformer.graphrag.admin.dto.CreateUserRequest;
import com.transformer.graphrag.common.BusinessException;
import com.transformer.graphrag.graph.repository.GraphRepository;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import com.transformer.graphrag.user.mapper.UserFeedbackMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.neo4j.core.Neo4jClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminServiceTest {

    @Test
    void shouldAssembleDashboardStats() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        UserFeedbackMapper userFeedbackMapper = mock(UserFeedbackMapper.class);
        Neo4jClient neo4jClient = mock(Neo4jClient.class);
        GraphRepository graphRepository = mock(GraphRepository.class);

        when(sysUserMapper.selectCount(null)).thenReturn(6L);
        when(chatHistoryMapper.selectCount(null)).thenReturn(21L);
        when(chatHistoryMapper.selectRecentTrend()).thenReturn(List.of(
                Map.of("date", "05-20", "count", 3),
                Map.of("date", "05-21", "count", 5)
        ));
        when(neo4jClient.query(anyString())).thenThrow(new RuntimeException("neo4j unavailable"));

        AdminService service = new AdminService(sysUserMapper, chatHistoryMapper, userFeedbackMapper, neo4jClient, graphRepository);

        Map<String, Object> stats = service.getDashboardStats();

        assertThat(stats).containsEntry("totalUsers", 6L);
        assertThat(stats).containsEntry("totalChats", 21L);
        assertThat(stats).containsEntry("totalNodes", 150L);
        assertThat(stats).containsEntry("totalRelations", 320L);
        assertThat((List<?>) stats.get("chatTrend")).hasSize(7);
    }

    @Test
    void shouldReturnPagedUsersWithoutPassword() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        UserFeedbackMapper userFeedbackMapper = mock(UserFeedbackMapper.class);
        Neo4jClient neo4jClient = mock(Neo4jClient.class);
        GraphRepository graphRepository = mock(GraphRepository.class);

        Page<SysUser> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(
                SysUser.builder()
                        .id(1001L)
                        .username("rookie")
                        .password("123456")
                        .email(null)
                        .phone(null)
                        .role("ADMIN")
                        .status(1)
                        .createTime(LocalDateTime.of(2026, 5, 21, 18, 0))
                        .build()
        ));

        when(sysUserMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(pageResult);

        AdminService service = new AdminService(sysUserMapper, chatHistoryMapper, userFeedbackMapper, neo4jClient, graphRepository);

        Map<String, Object> result = service.getUsers(1, 10);

        assertThat(result).containsEntry("total", 1L);
        List<Map<String, Object>> records = (List<Map<String, Object>>) result.get("records");
        assertThat(records).hasSize(1);
        assertThat(records.get(0)).containsEntry("username", "rookie");
        assertThat(records.get(0)).containsEntry("role", "ADMIN");
        assertThat(records.get(0)).doesNotContainKey("password");
    }

    @Test
    void shouldUpdateUserStatus() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        UserFeedbackMapper userFeedbackMapper = mock(UserFeedbackMapper.class);
        Neo4jClient neo4jClient = mock(Neo4jClient.class);
        GraphRepository graphRepository = mock(GraphRepository.class);

        when(sysUserMapper.update(any(), any())).thenReturn(1);

        AdminService service = new AdminService(sysUserMapper, chatHistoryMapper, userFeedbackMapper, neo4jClient, graphRepository);

        boolean updated = service.updateUserStatus(1001L, 0);

        assertThat(updated).isTrue();
        verify(sysUserMapper).update(any(), any());
    }

    @Test
    void shouldReturnPagedFeedbackList() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        UserFeedbackMapper userFeedbackMapper = mock(UserFeedbackMapper.class);
        Neo4jClient neo4jClient = mock(Neo4jClient.class);
        GraphRepository graphRepository = mock(GraphRepository.class);

        when(userFeedbackMapper.selectCount(null)).thenReturn(1L);
        when(userFeedbackMapper.selectFeedbackPage(0, 10)).thenReturn(List.of(
                Map.of(
                        "id", 1L,
                        "userId", 1001L,
                        "username", "rookie",
                        "feedbackType", "功能建议",
                        "content", "建议增加图谱节点高亮说明",
                        "contact", "rookie@example.com",
                        "createTime", "2026-05-21T21:00:00"
                )
        ));

        AdminService service = new AdminService(sysUserMapper, chatHistoryMapper, userFeedbackMapper, neo4jClient, graphRepository);

        Map<String, Object> result = service.getFeedbackList(1, 10);

        assertThat(result).containsEntry("total", 1L);
        assertThat((List<?>) result.get("records")).hasSize(1);
    }

    @Test
    void shouldCreateUser() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        UserFeedbackMapper userFeedbackMapper = mock(UserFeedbackMapper.class);
        Neo4jClient neo4jClient = mock(Neo4jClient.class);
        GraphRepository graphRepository = mock(GraphRepository.class);

        when(sysUserMapper.selectByUsername("new-user")).thenReturn(null);
        doAnswer(invocation -> {
            SysUser entity = invocation.getArgument(0);
            assertThat(entity.getEmail()).isNull();
            assertThat(entity.getPhone()).isNull();
            return 1;
        }).when(sysUserMapper).insert(any(SysUser.class));

        AdminService service = new AdminService(sysUserMapper, chatHistoryMapper, userFeedbackMapper, neo4jClient, graphRepository);

        Map<String, Object> created = service.createUser(new CreateUserRequest(
                "new-user",
                "123456",
                "USER",
                "",
                "",
                1
        ));

        assertThat(created).containsEntry("username", "new-user");
        assertThat(created).containsEntry("role", "USER");
        assertThat(created).containsEntry("status", 1);
        assertThat(created).doesNotContainKey("password");
        verify(sysUserMapper).insert(any(SysUser.class));
    }

    @Test
    void shouldRejectDuplicateUsernameWhenCreateUser() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        UserFeedbackMapper userFeedbackMapper = mock(UserFeedbackMapper.class);
        Neo4jClient neo4jClient = mock(Neo4jClient.class);
        GraphRepository graphRepository = mock(GraphRepository.class);

        when(sysUserMapper.selectByUsername("rookie")).thenReturn(
                SysUser.builder()
                        .id(1L)
                        .username("rookie")
                        .password("123456")
                        .status(1)
                        .role("ADMIN")
                        .build()
        );

        AdminService service = new AdminService(sysUserMapper, chatHistoryMapper, userFeedbackMapper, neo4jClient, graphRepository);

        assertThatThrownBy(() -> service.createUser(new CreateUserRequest(
                "rookie",
                "123456",
                "USER",
                null,
                null,
                1
        )))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("用户名已存在");

        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }
}
