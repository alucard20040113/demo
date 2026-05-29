package com.transformer.graphrag.admin.controller;

import com.transformer.graphrag.admin.dto.GraphNodeRequest;
import com.transformer.graphrag.admin.service.AdminGraphService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Validated
@RestController
@RequestMapping({"/api/admin/kg", "/api/admin"})
public class AdminGraphController {

    private final AdminGraphService adminGraphService;

    public AdminGraphController(AdminGraphService adminGraphService) {
        this.adminGraphService = adminGraphService;
    }

    @GetMapping("/nodes")
    public Map<String, Object> listNodes(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return Map.of(
                "code", 200,
                "data", adminGraphService.listNodes(page, size),
                "msg", "success"
        );
    }

    @GetMapping("/nodes/search")
    public Map<String, Object> searchNodes(@RequestParam("keyword") String keyword) {
        return Map.of(
                "code", 200,
                "data", adminGraphService.searchNodes(keyword),
                "msg", "success"
        );
    }

    @PostMapping("/nodes")
    public Map<String, Object> createNode(@Valid @RequestBody GraphNodeRequest request) {
        Map<String, Object> created = adminGraphService.addNodeWithRelation(request);
        return Map.of(
                "code", 200,
                "data", created,
                "msg", "success"
        );
    }

    @DeleteMapping("/nodes/{name}")
    public Map<String, Object> deleteNode(@PathVariable("name") String name) {
        boolean deleted = adminGraphService.deleteNode(name);
        return Map.of(
                "code", deleted ? 200 : 404,
                "data", Map.of(
                        "name", name,
                        "deleted", deleted
                ),
                "msg", deleted ? "success" : "node not found"
        );
    }
}
