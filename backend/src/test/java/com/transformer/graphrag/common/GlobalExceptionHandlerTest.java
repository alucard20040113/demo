package com.transformer.graphrag.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestExceptionController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldHandleIllegalArgumentExceptionAsBadRequest() throws Exception {
        mockMvc.perform(get("/test-exception/illegal-argument"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.msg").value("\u8bf7\u6c42\u53c2\u6570\u9519\u8bef: \u975e\u6cd5\u53c2\u6570"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void shouldHandleBusinessExceptionAsInternalServerError() throws Exception {
        mockMvc.perform(get("/test-exception/business"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("\u7cfb\u7edf\u5185\u90e8\u9519\u8bef: \u56fe\u8c31\u6807\u7b7e\u4e0d\u5408\u6cd5"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    void shouldHandleGenericExceptionAsInternalServerError() throws Exception {
        mockMvc.perform(get("/test-exception/runtime"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("\u7cfb\u7edf\u5185\u90e8\u9519\u8bef: \u670d\u52a1\u6682\u65f6\u4e0d\u53ef\u7528\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @RestController
    @RequestMapping("/test-exception")
    static class TestExceptionController {

        @GetMapping("/illegal-argument")
        public String illegalArgument() {
            throw new IllegalArgumentException("\u975e\u6cd5\u53c2\u6570");
        }

        @GetMapping("/business")
        public String business() {
            throw new BusinessException("\u56fe\u8c31\u6807\u7b7e\u4e0d\u5408\u6cd5");
        }

        @GetMapping("/runtime")
        public String runtime() {
            throw new RuntimeException("\u6570\u636e\u5e93\u8fde\u63a5\u5931\u8d25");
        }
    }
}
