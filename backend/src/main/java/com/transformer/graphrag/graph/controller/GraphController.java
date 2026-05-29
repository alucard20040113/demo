package com.transformer.graphrag.graph.controller;

import com.transformer.graphrag.graph.dto.GraphView;
import com.transformer.graphrag.graph.service.GraphQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/graph")
public class GraphController {

    private final GraphQueryService graphQueryService;

    public GraphController(GraphQueryService graphQueryService) {
        this.graphQueryService = graphQueryService;
    }

    @GetMapping("/global")
    public GraphView globalGraph() {
        return graphQueryService.findGlobalGraphView();
    }
}
