package com.transformer.graphrag.auth.controller;

import com.transformer.graphrag.auth.JwtUtil;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserMapper sysUserMapper;
    private final JwtUtil jwtUtil;

    public AuthController(SysUserMapper sysUserMapper, JwtUtil jwtUtil) {
        this.sysUserMapper = sysUserMapper;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        SysUser user = sysUserMapper.selectByUsername(request.username());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "code", 401,
                            "data", Map.of(),
                            "msg", "invalid username or password"
                    ));
        }

        if (!user.getPassword().equals(request.password())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "code", 401,
                            "data", Map.of(),
                            "msg", "invalid username or password"
                    ));
        }

        String role = user.getRole() == null || user.getRole().isBlank() ? "USER" : user.getRole();
        String token = jwtUtil.generateToken(String.valueOf(user.getId()), role);
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "data", Map.of(
                        "token", token,
                        "role", role,
                        "username", user.getUsername()
                ),
                "msg", "success"
        ));
    }

    public record LoginRequest(
            @NotBlank(message = "username must not be blank")
            String username,
            @NotBlank(message = "password must not be blank")
            String password
    ) {
    }
}
