package com.transformer.graphrag.chat.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChatRequestJsonTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldDeserializeMessageFieldFromFrontendPayload() throws Exception {
        String json = """
                {
                  "message": "主变压器出现油温升高时应关注哪些问题"
                }
                """;

        ChatRequest request = objectMapper.readValue(json, ChatRequest.class);

        assertThat(request.message()).isEqualTo("主变压器出现油温升高时应关注哪些问题");
    }
}
