package com.transformer.graphrag.admin.controller;

import com.transformer.graphrag.admin.dto.CreateUserRequest;
import com.transformer.graphrag.admin.service.AdminService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminControllerTest {

    @Test
    void shouldReturnDashboardStats() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.getDashboardStats()).thenReturn(Map.of(
                "totalUsers", 12L,
                "totalChats", 38L,
                "totalNodes", 150L,
                "totalRelations", 320L,
                "chatTrend", List.of(Map.of("date", "05-21", "count", 8))
        ));

        AdminController controller = new AdminController(adminService);

        Map<String, Object> response = controller.getDashboardStats();

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("totalUsers", 12L);
        assertThat(data).containsEntry("totalNodes", 150L);

        verify(adminService).getDashboardStats();
    }

    @Test
    void shouldReturnPagedUsers() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.getUsers(1, 10)).thenReturn(Map.of(
                "records", List.of(Map.of("id", 1001L, "username", "rookie", "status", 1)),
                "total", 1L,
                "page", 1L,
                "size", 10L,
                "pages", 1L
        ));

        AdminController controller = new AdminController(adminService);

        Map<String, Object> response = controller.getUsers(1, 10);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");

        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("total", 1L);

        verify(adminService).getUsers(1, 10);
    }

    @Test
    void shouldReturnPagedAuditLogs() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.getAuditLogs(1, 10)).thenReturn(Map.of(
                "records", List.of(Map.of(
                        "id", 1L,
                        "userId", 1001L,
                        "username", "rookie",
                        "question", "油温升高时应关注什么问题",
                        "answer", "建议优先检查冷却系统",
                        "createTime", "2026-05-21T18:00:00"
                )),
                "total", 1L,
                "page", 1,
                "size", 10,
                "pages", 1L
        ));

        AdminController controller = new AdminController(adminService);

        Map<String, Object> response = controller.getAuditLogs(1, 10);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        verify(adminService).getAuditLogs(1, 10);
    }

    @Test
    void shouldUpdateUserStatus() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.updateUserStatus(1001L, 0)).thenReturn(true);

        AdminController controller = new AdminController(adminService);

        Map<String, Object> response = controller.updateUserStatus(
                1001L,
                new AdminController.UpdateUserStatusRequest(0)
        );

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("updated", true);
        assertThat(data).containsEntry("status", 0);

        verify(adminService).updateUserStatus(1001L, 0);
    }

    @Test
    void shouldUpdateUserRole() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.updateUserRole(1001L, "ADMIN")).thenReturn(true);

        AdminController controller = new AdminController(adminService);

        Map<String, Object> response = controller.updateUserRole(
                1001L,
                new AdminController.UpdateUserRoleRequest("ADMIN")
        );

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("updated", true);
        assertThat(data).containsEntry("role", "ADMIN");

        verify(adminService).updateUserRole(1001L, "ADMIN");
    }

    @Test
    void shouldReturnPagedFeedbackRecords() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.getFeedbackList(1, 10)).thenReturn(Map.of(
                "records", List.of(Map.of(
                        "id", 1L,
                        "userId", 1001L,
                        "username", "rookie",
                        "feedbackType", "功能建议",
                        "content", "建议增加图谱节点高亮说明",
                        "contact", "rookie@example.com",
                        "createTime", "2026-05-21T21:00:00"
                )),
                "total", 1L,
                "page", 1,
                "size", 10,
                "pages", 1L
        ));

        AdminController controller = new AdminController(adminService);

        Map<String, Object> response = controller.getFeedbackList(1, 10);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        verify(adminService).getFeedbackList(1, 10);
    }

    @Test
    void shouldCreateUser() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.createUser(new CreateUserRequest(
                "tester",
                "123456",
                "USER",
                null,
                null,
                1
        ))).thenReturn(Map.of(
                "id", 1002L,
                "username", "tester",
                "role", "USER",
                "email", "",
                "phone", "",
                "status", 1,
                "createTime", "2026-05-22T10:00:00"
        ));

        AdminController controller = new AdminController(adminService);

        Map<String, Object> response = controller.createUser(new CreateUserRequest(
                "tester",
                "123456",
                "USER",
                null,
                null,
                1
        ));

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertThat(data).containsEntry("username", "tester");
        assertThat(data).containsEntry("role", "USER");
    }
}
