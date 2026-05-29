package com.transformer.graphrag.graph.repository;

import org.springframework.data.annotation.Id;
import org.springframework.data.neo4j.core.schema.Node;

@Node("Phenomenon")
public class GraphQueryAnchor {

    @Id
    private String id;

    public GraphQueryAnchor() {
    }

    public GraphQueryAnchor(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
