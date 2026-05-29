package com.transformer.graphrag.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.neo4j.core.Neo4jClient;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class GraphDataBootstrapTest {

    @Test
    void shouldSkipGraphInitializationWhenNeo4jPortIsClosed() throws Exception {
        Neo4jClient neo4jClient = mock(Neo4jClient.class);
        GraphDataBootstrap bootstrap = new GraphDataBootstrap();

        ApplicationRunner runner = bootstrap.graphDataBootstrapRunner(neo4jClient, "bolt://127.0.0.1:1");

        runner.run(null);

        verify(neo4jClient, never()).query("MATCH (n) RETURN count(n) AS total");
    }
}
