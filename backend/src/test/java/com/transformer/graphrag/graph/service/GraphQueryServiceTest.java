package com.transformer.graphrag.graph.service;

import com.transformer.graphrag.graph.model.GraphSubgraph;
import com.transformer.graphrag.graph.dto.GraphView;
import com.transformer.graphrag.graph.repository.GraphPathRow;
import com.transformer.graphrag.graph.repository.GraphRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GraphQueryServiceTest {

    @Test
    void shouldConvertNeo4jRowsIntoGraphSubgraphWithRealRelations() {
        GraphRepository graphRepository = mock(GraphRepository.class);
        GraphQueryService graphQueryService = new GraphQueryService(graphRepository);

        GraphPathRow row = new GraphPathRow(
                List.of(
                        Map.of("id", "n1", "name", "主变压器", "type", "Transformer"),
                        Map.of("id", "n2", "name", "绕组", "type", "Component"),
                        Map.of("id", "n3", "name", "过热故障", "type", "Fault")
                ),
                List.of(
                        Map.of(
                                "sourceId", "n1",
                                "sourceName", "主变压器",
                                "relation", "CONTAINS",
                                "targetId", "n2",
                                "targetName", "绕组"
                        ),
                        Map.of(
                                "sourceId", "n2",
                                "sourceName", "绕组",
                                "relation", "POSSIBLE_FAULT",
                                "targetId", "n3",
                                "targetName", "过热故障"
                        )
                )
        );

        when(graphRepository.findSubgraphWithinTwoHops("绕组")).thenReturn(List.of(row));

        GraphSubgraph subgraph = graphQueryService.findSubgraphWithinTwoHops(List.of("绕组"));

        assertThat(subgraph.nodes()).hasSize(3);
        assertThat(subgraph.edges()).hasSize(2);
        assertThat(subgraph.nodes())
                .extracting(node -> node.name() + ":" + node.type())
                .contains("主变压器:Transformer", "绕组:Component", "过热故障:Fault");
        assertThat(subgraph.edges())
                .extracting(edge -> edge.sourceName() + "-" + edge.relation() + "-" + edge.targetName())
                .contains("主变压器-CONTAINS-绕组", "绕组-POSSIBLE_FAULT-过热故障");
    }

    @Test
    void shouldBuildFocusedGraphViewForQaModeInsteadOfReturningWholeSubgraph() {
        GraphRepository graphRepository = mock(GraphRepository.class);
        GraphQueryService graphQueryService = new GraphQueryService(graphRepository);

        GraphSubgraph subgraph = new GraphSubgraph(
                List.of(
                        new com.transformer.graphrag.graph.model.GraphNode("n1", "主变压器", "Transformer"),
                        new com.transformer.graphrag.graph.model.GraphNode("n2", "顶层油温升高", "Monitor"),
                        new com.transformer.graphrag.graph.model.GraphNode("n3", "过热故障", "Fault"),
                        new com.transformer.graphrag.graph.model.GraphNode("n4", "检查负荷与冷却系统", "Maintenance"),
                        new com.transformer.graphrag.graph.model.GraphNode("n5", "套管", "Component"),
                        new com.transformer.graphrag.graph.model.GraphNode("n6", "套管局部放电", "Fault")
                ),
                List.of(
                        new com.transformer.graphrag.graph.model.GraphEdge("n2", "顶层油温升高", "INDICATES", "n3", "过热故障"),
                        new com.transformer.graphrag.graph.model.GraphEdge("n3", "过热故障", "RECOMMENDS", "n4", "检查负荷与冷却系统"),
                        new com.transformer.graphrag.graph.model.GraphEdge("n1", "主变压器", "CONTAINS", "n5", "套管"),
                        new com.transformer.graphrag.graph.model.GraphEdge("n5", "套管", "POSSIBLE_FAULT", "n6", "套管局部放电")
                )
        );

        GraphView graphView = graphQueryService.toFocusedGraphView(subgraph, List.of("油温升高", "油温"));

        assertThat(graphView.nodes())
                .extracting(node -> node.name() + ":" + node.category())
                .contains("顶层油温升高:Monitor", "过热故障:Fault", "检查负荷与冷却系统:Maintenance");
        assertThat(graphView.nodes())
                .extracting(node -> node.name())
                .doesNotContain("套管", "套管局部放电");
        assertThat(graphView.links())
                .extracting(link -> link.source() + "-" + link.relation() + "-" + link.target())
                .contains("顶层油温升高-INDICATES-过热故障", "过热故障-RECOMMENDS-检查负荷与冷却系统");
    }
}
