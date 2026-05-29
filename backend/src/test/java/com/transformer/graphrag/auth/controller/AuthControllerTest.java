package com.transformer.graphrag.auth.controller;

import com.transformer.graphrag.auth.JwtUtil;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllerTest {

    @Test
    void shouldReturnTokenWhenUsernameAndPasswordMatch() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        JwtUtil jwtUtil = mock(JwtUtil.class);

        SysUser user = SysUser.builder()
                .id(1001L)
                .username("rookie")
                .password("123456")
                .status(1)
                .role("USER")
                .build();

        when(sysUserMapper.selectByUsername("rookie")).thenReturn(user);
        when(jwtUtil.generateToken("1001", "USER")).thenReturn("jwt-token");

        AuthController controller = new AuthController(sysUserMapper, jwtUtil);

        ResponseEntity<Map<String, Object>> response = controller.login(
                new AuthController.LoginRequest("rookie", "123456")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).containsEntry("code", 200);
        assertThat(response.getBody()).containsEntry("msg", "success");
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data).containsEntry("token", "jwt-token");
        assertThat(data).containsEntry("role", "USER");
        assertThat(data).containsEntry("username", "rookie");

        verify(sysUserMapper).selectByUsername("rookie");
        verify(jwtUtil).generateToken("1001", "USER");
    }

    @Test
    void shouldRejectLoginWhenPasswordDoesNotMatch() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        JwtUtil jwtUtil = mock(JwtUtil.class);

        SysUser user = SysUser.builder()
                .id(1001L)
                .username("rookie")
                .password("correct-password")
                .status(1)
                .role("USER")
                .build();

        when(sysUserMapper.selectByUsername("rookie")).thenReturn(user);

        AuthController controller = new AuthController(sysUserMapper, jwtUtil);

        ResponseEntity<Map<String, Object>> response = controller.login(
                new AuthController.LoginRequest("rookie", "wrong-password")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).containsEntry("code", 401);
        assertThat(response.getBody()).containsEntry("msg", "invalid username or password");
    }
}
