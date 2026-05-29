package com.transformer.graphrag.graph.dto;

import java.util.List;

public record GraphView(
        List<GraphViewNode> nodes,
        List<GraphViewLink> links
) {
}
