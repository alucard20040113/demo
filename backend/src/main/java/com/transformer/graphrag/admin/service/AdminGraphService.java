package com.transformer.graphrag.admin.service;

import com.transformer.graphrag.admin.dto.GraphNodeRequest;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminGraphService {

    private static final List<String> ALLOWED_LABELS = List.of(
            "Transformer", "Component", "Fault", "Phenomenon", "Monitor", "TestMethod", "Maintenance"
    );
    private static final List<String> ALLOWED_RELATION_TYPES = List.of(
            "INDICATES", "CONTAINS", "MANIFESTS_AS", "RECOMMENDS", "POSSIBLE_FAULT"
    );
    private static final List<String> ALLOWED_DIRECTIONS = List.of("OUT", "IN");

    private final Neo4jClient neo4jClient;

    public AdminGraphService(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    public Map<String, Object> listNodes(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        long skip = (long) (safePage - 1) * safeSize;

        long total = neo4jClient.query("MATCH (n) RETURN count(n) AS total")
                .fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get("total").asLong())
                .one()
                .orElse(0L);

        List<Map<String, Object>> records = neo4jClient.query("""
                        MATCH (n)
                        RETURN n.name AS name, head(labels(n)) AS label
                        ORDER BY n.name ASC
                        SKIP $skip
                        LIMIT $limit
                        """)
                .bind(skip).to("skip")
                .bind(safeSize).to("limit")
                .fetch()
                .all()
                .stream()
                .map(row -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", row.get("name"));
                    item.put("label", row.get("label"));
                    return item;
                })
                .toList();

        long pages = total == 0 ? 0 : (total + safeSize - 1) / safeSize;

        return Map.of(
                "records", records,
                "total", total,
                "page", safePage,
                "size", safeSize,
                "pages", pages
        );
    }

    public List<Map<String, String>> searchNodes(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }

        return neo4jClient.query("""
                        MATCH (n)
                        WHERE n.name CONTAINS $keyword
                        RETURN n.name AS name, labels(n)[0] AS label
                        ORDER BY n.name ASC
                        LIMIT 20
                        """)
                .bind(keyword.trim()).to("keyword")
                .fetch()
                .all()
                .stream()
                .map(row -> {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("name", String.valueOf(row.get("name")));
                    item.put("label", String.valueOf(row.get("label")));
                    return item;
                })
                .toList();
    }

    public Map<String, Object> createNode(String name, String label) {
        String normalizedLabel = normalizeLabel(label);

        neo4jClient.query("""
                        MERGE (n:`%s` {name: $name})
                        RETURN n.name AS name, head(labels(n)) AS label
                        """.formatted(normalizedLabel))
                .bind(name.trim()).to("name")
                .run();

        return Map.of(
                "name", name.trim(),
                "label", normalizedLabel
        );
    }

    public Map<String, Object> addNodeWithRelation(GraphNodeRequest request) {
        String normalizedName = normalizeRequiredText(request.name(), "name");
        String normalizedLabel = normalizeLabel(request.label());

        boolean hasRelationContext = StringUtils.hasText(request.targetNodeName())
                || StringUtils.hasText(request.relationType())
                || StringUtils.hasText(request.direction());

        String cypher;
        Neo4jClient.RunnableSpec query;

        if (!hasRelationContext) {
            cypher = String.format("""
                    MERGE (n:%s {name: $name})
                    RETURN n.name AS name, head(labels(n)) AS label
                    """, normalizedLabel);

            query = neo4jClient.query(cypher)
                    .bind(normalizedName).to("name");
        } else {
            String targetNodeName = normalizeRequiredText(request.targetNodeName(), "targetNodeName");
            String relationType = normalizeRelationType(request.relationType());
            String direction = normalizeDirection(request.direction());

            cypher = switch (direction) {
                case "OUT" -> String.format("""
                        MATCH (t {name: $targetNodeName})
                        MERGE (n:%s {name: $name})
                        MERGE (n)-[:%s]->(t)
                        RETURN n.name AS name, head(labels(n)) AS label
                        """, normalizedLabel, relationType);
                case "IN" -> String.format("""
                        MATCH (t {name: $targetNodeName})
                        MERGE (n:%s {name: $name})
                        MERGE (t)-[:%s]->(n)
                        RETURN n.name AS name, head(labels(n)) AS label
                        """, normalizedLabel, relationType);
                default -> throw new IllegalArgumentException("unsupported direction");
            };

            query = neo4jClient.query(cypher)
                    .bind(normalizedName).to("name")
                    .bind(targetNodeName).to("targetNodeName");
        }

        return query.fetch()
                .one()
                .map(row -> {
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("name", String.valueOf(row.get("name")));
                    result.put("label", String.valueOf(row.get("label")));
                    return result;
                })
                .orElseThrow(() -> new IllegalArgumentException("target node not found"));
    }

    public boolean deleteNode(String name) {
        if (!StringUtils.hasText(name)) {
            return false;
        }

        long count = neo4jClient.query("""
                        MATCH (n {name: $name})
                        WITH count(n) AS total
                        MATCH (n {name: $name})
                        DETACH DELETE n
                        RETURN total
                        """)
                .bind(name).to("name")
                .fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get("total").asLong())
                .one()
                .orElse(0L);

        return count > 0;
    }

    private String normalizeLabel(String label) {
        String candidate = label == null ? "" : label.trim();
        if (!ALLOWED_LABELS.contains(candidate)) {
            throw new IllegalArgumentException("unsupported graph label");
        }
        return candidate;
    }

    private String normalizeRelationType(String relationType) {
        String candidate = normalizeRequiredText(relationType, "relationType").toUpperCase();
        if (!ALLOWED_RELATION_TYPES.contains(candidate)) {
            throw new IllegalArgumentException("unsupported relation type");
        }
        return candidate;
    }

    private String normalizeDirection(String direction) {
        String candidate = normalizeRequiredText(direction, "direction").toUpperCase();
        if (!ALLOWED_DIRECTIONS.contains(candidate)) {
            throw new IllegalArgumentException("unsupported direction");
        }
        return candidate;
    }

    private String normalizeRequiredText(String value, String fieldName) {
        String candidate = value == null ? "" : value.trim();
        if (!StringUtils.hasText(candidate)) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return candidate;
    }
}
