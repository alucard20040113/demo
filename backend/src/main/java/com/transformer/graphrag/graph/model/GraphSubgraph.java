package com.transformer.graphrag.graph.model;

import java.util.List;

public record GraphSubgraph(
        List<GraphNode> nodes,
        List<GraphEdge> edges
) {
}
