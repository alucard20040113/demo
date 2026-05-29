package com.transformer.graphrag.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HomeControllerTest {

    @Test
    void shouldRenderBackendHomePage() {
        HomeController controller = new HomeController();

        String html = controller.home();

        assertThat(html).contains("变压器状态诊断 GraphRAG 后端已启动");
        assertThat(html).contains("/api/chat");
        assertThat(html).contains("http://127.0.0.1:5173/login");
    }
}
