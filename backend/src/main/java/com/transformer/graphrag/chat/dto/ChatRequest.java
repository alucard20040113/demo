package com.transformer.graphrag.chat.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;

public record ChatRequest(
        @JsonAlias("question")
        @NotBlank(message = "message must not be blank")
        String message,
        String phenomenon,
        String sessionId
) {
}
