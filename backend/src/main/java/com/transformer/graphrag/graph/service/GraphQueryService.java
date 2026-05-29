package com.transformer.graphrag.graph.service;

import com.transformer.graphrag.graph.dto.GraphView;
import com.transformer.graphrag.graph.dto.GraphViewLink;
import com.transformer.graphrag.graph.dto.GraphViewNode;
import com.transformer.graphrag.graph.model.GraphEdge;
import com.transformer.graphrag.graph.model.GraphNode;
import com.transformer.graphrag.graph.model.GraphSubgraph;
import com.transformer.graphrag.graph.repository.GraphPathRow;
import com.transformer.graphrag.graph.repository.GraphRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
public class GraphQueryService {

    private static final String TWO_HOP_QUERY_DESCRIPTION =
            "MATCH (start)-[*1..2]-(neighbor) WHERE start.name CONTAINS $keyword RETURN nodes + relationships";

    private final GraphRepository graphRepository;

    public GraphQueryService(GraphRepository graphRepository) {
        this.graphRepository = graphRepository;
    }

    public GraphSubgraph findSubgraphWithinTwoHops(List<String> keywords) {
        log.info("准备查询图数据库，候选关键词: {}", keywords);
        log.info("执行 Neo4j 查询模板: {}", TWO_HOP_QUERY_DESCRIPTION);

        Map<String, GraphNode> nodes = new LinkedHashMap<>();
        Map<String, GraphEdge> edges = new LinkedHashMap<>();

        for (String keyword : keywords) {
            List<GraphPathRow> rows = graphRepository.findSubgraphWithinTwoHops(keyword);
            GraphSubgraph partialSubgraph = toSubgraph(rows);
            partialSubgraph.nodes().forEach(node -> nodes.put(node.id(), node));
            partialSubgraph.edges().forEach(edge -> {
                String edgeKey = edge.sourceId() + "->" + edge.targetId() + ":" + edge.relation();
                edges.put(edgeKey, edge);
            });
        }

        GraphSubgraph mergedSubgraph = new GraphSubgraph(
                new ArrayList<>(nodes.values()),
                new ArrayList<>(edges.values())
        );

        log.info("图谱检索完成，关键词: {}，召回节点数: {}，召回关系数: {}",
                keywords, mergedSubgraph.nodes().size(), mergedSubgraph.edges().size());

        return mergedSubgraph;
    }

    public GraphView findSubgraphViewWithinTwoHops(List<String> keywords) {
        return toGraphView(findSubgraphWithinTwoHops(keywords));
    }

    public GraphView findGlobalGraphView() {
        log.info("准备查询全局图谱视图。");
        List<GraphPathRow> rows = graphRepository.findGlobalGraph();
        GraphSubgraph subgraph = toSubgraph(rows);
        log.info("全局图谱检索完成，节点数: {}，关系数: {}",
                subgraph.nodes().size(), subgraph.edges().size());
        return toGraphView(subgraph);
    }

    private GraphSubgraph toSubgraph(List<GraphPathRow> rows) {
        Map<String, GraphNode> nodes = new LinkedHashMap<>();
        Map<String, GraphEdge> edges = new LinkedHashMap<>();

        for (GraphPathRow row : rows) {
            for (Map<String, Object> rawNode : safeList(row.nodes())) {
                GraphNode node = new GraphNode(
                        stringValue(rawNode.get("id")),
                        stringValue(rawNode.get("name")),
                        stringValue(rawNode.get("type"))
                );
                nodes.put(node.id(), node);
            }

            for (Map<String, Object> rawEdge : safeList(row.relationships())) {
                GraphEdge edge = new GraphEdge(
                        stringValue(rawEdge.get("sourceId")),
                        stringValue(rawEdge.get("sourceName")),
                        stringValue(rawEdge.get("relation")),
                        stringValue(rawEdge.get("targetId")),
                        stringValue(rawEdge.get("targetName"))
                );
                String edgeKey = edge.sourceId() + "->" + edge.targetId() + ":" + edge.relation();
                edges.put(edgeKey, edge);
            }
        }

        return new GraphSubgraph(new ArrayList<>(nodes.values()), new ArrayList<>(edges.values()));
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private List<Map<String, Object>> safeList(List<Map<String, Object>> rawList) {
        return Objects.requireNonNullElse(rawList, List.of());
    }

    public GraphView toGraphView(GraphSubgraph subgraph) {
        List<GraphViewNode> nodes = subgraph.nodes().stream()
                .map(node -> new GraphViewNode(node.id(), node.name(), node.type()))
                .toList();

        List<GraphViewLink> links = subgraph.edges().stream()
                .map(edge -> new GraphViewLink(edge.sourceName(), edge.targetName(), edge.relation()))
                .toList();

        return new GraphView(nodes, links);
    }

    public GraphView toFocusedGraphView(GraphSubgraph subgraph, List<String> keywords) {
        if (subgraph.nodes().isEmpty() || subgraph.edges().isEmpty()) {
            return toGraphView(subgraph);
        }

        Set<String> matchedNodeIds = new HashSet<>();
        for (GraphNode node : subgraph.nodes()) {
            if (keywords.stream().anyMatch(keyword -> node.name().contains(keyword))) {
                matchedNodeIds.add(node.id());
            }
        }

        Set<String> focusNodeIds = new HashSet<>(matchedNodeIds);
        for (GraphEdge edge : subgraph.edges()) {
            if (matchedNodeIds.contains(edge.sourceId()) || matchedNodeIds.contains(edge.targetId())) {
                focusNodeIds.add(edge.sourceId());
                focusNodeIds.add(edge.targetId());
            }
        }

        boolean expanded;
        do {
            expanded = false;
            for (GraphEdge edge : subgraph.edges()) {
                boolean sourceFocused = focusNodeIds.contains(edge.sourceId());
                boolean targetFocused = focusNodeIds.contains(edge.targetId());
                if (sourceFocused ^ targetFocused) {
                    GraphNode nextNode = sourceFocused
                            ? findNodeById(subgraph, edge.targetId())
                            : findNodeById(subgraph, edge.sourceId());
                    if (nextNode != null && isEvidenceNodeType(nextNode.type())) {
                        boolean addedSource = focusNodeIds.add(edge.sourceId());
                        boolean addedTarget = focusNodeIds.add(edge.targetId());
                        expanded = expanded || addedSource || addedTarget;
                    }
                }
            }
        } while (expanded);

        List<GraphNode> focusedNodes = subgraph.nodes().stream()
                .filter(node -> focusNodeIds.contains(node.id()))
                .limit(14)
                .toList();

        Set<String> focusedNodeIds = focusedNodes.stream()
                .map(GraphNode::id)
                .collect(java.util.stream.Collectors.toSet());

        List<GraphEdge> focusedEdges = subgraph.edges().stream()
                .filter(edge -> focusedNodeIds.contains(edge.sourceId()) && focusedNodeIds.contains(edge.targetId()))
                .limit(18)
                .toList();

        return toGraphView(new GraphSubgraph(focusedNodes, focusedEdges));
    }

    private GraphNode findNodeById(GraphSubgraph subgraph, String nodeId) {
        return subgraph.nodes().stream()
                .filter(node -> node.id().equals(nodeId))
                .findFirst()
                .orElse(null);
    }

    private boolean isEvidenceNodeType(String type) {
        return "Fault".equals(type)
                || "Maintenance".equals(type)
                || "Monitor".equals(type)
                || "Phenomenon".equals(type)
                || "TestMethod".equals(type);
    }
}
