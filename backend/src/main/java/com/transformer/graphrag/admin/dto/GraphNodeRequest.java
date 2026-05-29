package com.transformer.graphrag.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record GraphNodeRequest(
        @NotBlank(message = "name must not be blank")
        String name,
        @NotBlank(message = "label must not be blank")
        String label,
        String targetNodeName,
        String relationType,
        String direction
) {
}
