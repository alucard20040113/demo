package com.transformer.graphrag.admin.controller;

import com.transformer.graphrag.admin.dto.GraphNodeRequest;
import com.transformer.graphrag.admin.service.AdminGraphService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminGraphControllerTest {

    @Test
    void shouldReturnPagedGraphNodes() {
        AdminGraphService adminGraphService = mock(AdminGraphService.class);
        when(adminGraphService.listNodes(1, 10)).thenReturn(Map.of(
                "records", List.of(Map.of("name", "过热故障", "label", "Fault")),
                "total", 1L,
                "page", 1,
                "size", 10,
                "pages", 1L
        ));

        AdminGraphController controller = new AdminGraphController(adminGraphService);

        Map<String, Object> response = controller.listNodes(1, 10);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        verify(adminGraphService).listNodes(1, 10);
    }

    @Test
    void shouldSearchGraphNodesByKeyword() {
        AdminGraphService adminGraphService = mock(AdminGraphService.class);
        when(adminGraphService.searchNodes("油温")).thenReturn(List.of(
                Map.of("name", "油温升高", "label", "Monitor"),
                Map.of("name", "顶层油温", "label", "Monitor")
        ));

        AdminGraphController controller = new AdminGraphController(adminGraphService);

        Map<String, Object> response = controller.searchNodes("油温");

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        verify(adminGraphService).searchNodes("油温");
    }

    @Test
    void shouldCreateNodeWithOptionalRelation() {
        AdminGraphService adminGraphService = mock(AdminGraphService.class);
        GraphNodeRequest request = new GraphNodeRequest(
                "油温升高",
                "Monitor",
                "过热故障",
                "INDICATES",
                "OUT"
        );

        when(adminGraphService.addNodeWithRelation(request)).thenReturn(Map.of(
                "name", "油温升高",
                "label", "Monitor"
        ));

        AdminGraphController controller = new AdminGraphController(adminGraphService);

        Map<String, Object> response = controller.createNode(request);

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        verify(adminGraphService).addNodeWithRelation(request);
    }

    @Test
    void shouldDeleteNode() {
        AdminGraphService adminGraphService = mock(AdminGraphService.class);
        when(adminGraphService.deleteNode("油温升高")).thenReturn(true);

        AdminGraphController controller = new AdminGraphController(adminGraphService);

        Map<String, Object> response = controller.deleteNode("油温升高");

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        verify(adminGraphService).deleteNode("油温升高");
    }
}
