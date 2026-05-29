package com.transformer.graphrag.admin.controller;

import com.transformer.graphrag.admin.dto.CreateUserRequest;
import com.transformer.graphrag.admin.service.AdminService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard/stats")
    public Map<String, Object> getDashboardStats() {
        return Map.of(
                "code", 200,
                "data", adminService.getDashboardStats(),
                "msg", "success"
        );
    }

    @GetMapping("/users")
    public Map<String, Object> getUsers(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size
    ) {
        return Map.of(
                "code", 200,
                "data", adminService.getUsers((int) page, (int) size),
                "msg", "success"
        );
    }

    @GetMapping("/audit-logs")
    public Map<String, Object> getAuditLogs(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size
    ) {
        return Map.of(
                "code", 200,
                "data", adminService.getAuditLogs((int) page, (int) size),
                "msg", "success"
        );
    }

    @GetMapping("/feedback")
    public Map<String, Object> getFeedbackList(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size
    ) {
        return Map.of(
                "code", 200,
                "data", adminService.getFeedbackList((int) page, (int) size),
                "msg", "success"
        );
    }

    @PostMapping("/users")
    public Map<String, Object> createUser(@Valid @RequestBody CreateUserRequest request) {
        return Map.of(
                "code", 200,
                "data", adminService.createUser(request),
                "msg", "success"
        );
    }

    @PutMapping("/users/{id}/status")
    public Map<String, Object> updateUserStatus(
            @PathVariable("id") Long id,
            @Validated @RequestBody UpdateUserStatusRequest request
    ) {
        boolean updated = adminService.updateUserStatus(id, request.status());

        return Map.of(
                "code", updated ? 200 : 404,
                "data", Map.of(
                        "id", id,
                        "status", request.status(),
                        "updated", updated
                ),
                "msg", updated ? "success" : "user not found"
        );
    }

    @PutMapping("/users/{id}/role")
    public Map<String, Object> updateUserRole(
            @PathVariable("id") Long id,
            @Validated @RequestBody UpdateUserRoleRequest request
    ) {
        boolean updated = adminService.updateUserRole(id, request.role());

        return Map.of(
                "code", updated ? 200 : 404,
                "data", Map.of(
                        "id", id,
                        "role", request.role(),
                        "updated", updated
                ),
                "msg", updated ? "success" : "user not found"
        );
    }

    public record UpdateUserStatusRequest(
            @NotNull(message = "status must not be null")
            @Min(value = 0, message = "status must be 0 or 1")
            @Max(value = 1, message = "status must be 0 or 1")
            Integer status
    ) {
    }

    public record UpdateUserRoleRequest(
            @NotNull(message = "role must not be null")
            String role
    ) {
    }
}
