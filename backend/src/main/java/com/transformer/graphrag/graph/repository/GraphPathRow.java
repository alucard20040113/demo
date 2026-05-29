package com.transformer.graphrag.graph.repository;

import java.util.List;
import java.util.Map;

public record GraphPathRow(
        List<Map<String, Object>> nodes,
        List<Map<String, Object>> relationships
) {
}
