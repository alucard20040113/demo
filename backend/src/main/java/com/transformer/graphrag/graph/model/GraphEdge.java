package com.transformer.graphrag.graph.model;

public record GraphEdge(
        String sourceId,
        String sourceName,
        String relation,
        String targetId,
        String targetName
) {
}
