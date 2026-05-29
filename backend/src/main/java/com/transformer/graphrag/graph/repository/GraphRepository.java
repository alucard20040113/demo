package com.transformer.graphrag.graph.repository;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GraphRepository extends Neo4jRepository<GraphQueryAnchor, String> {

    @Query("""
            MATCH (start)
            WHERE start.name CONTAINS $keyword
            OPTIONAL MATCH p=(start)-[*1..2]-(neighbor)
            WITH [node IN collect(DISTINCT start) + collect(DISTINCT neighbor) WHERE node IS NOT NULL] AS rawNodes,
                 collect(p) AS paths
            UNWIND CASE WHEN size(paths) = 0 THEN [null] ELSE paths END AS path
            UNWIND CASE WHEN path IS NULL THEN [null] ELSE relationships(path) END AS rel
            WITH rawNodes, collect(DISTINCT rel) AS uniqueRels
            RETURN
              [node IN rawNodes | {
                id: coalesce(node.id, elementId(node)),
                name: node.name,
                type: head(labels(node))
              }] AS nodes,
              [rel IN [r IN uniqueRels WHERE r IS NOT NULL] | {
                sourceId: coalesce(startNode(rel).id, elementId(startNode(rel))),
                sourceName: startNode(rel).name,
                relation: type(rel),
                targetId: coalesce(endNode(rel).id, elementId(endNode(rel))),
                targetName: endNode(rel).name
              }] AS relationships
            """)
    List<GraphPathRow> findSubgraphWithinTwoHops(@Param("keyword") String keyword);

    @Query("""
            MATCH p=()-[rel]->()
            WITH collect(p)[0..300] AS paths
            UNWIND CASE WHEN size(paths) = 0 THEN [null] ELSE paths END AS path
            WITH collect(DISTINCT path) AS keptPaths
            WITH
              [node IN reduce(allNodes = [], p IN keptPaths |
                allNodes + CASE WHEN p IS NULL THEN [] ELSE nodes(p) END
              ) WHERE node IS NOT NULL] AS rawNodes,
              reduce(allRels = [], p IN keptPaths |
                allRels + CASE WHEN p IS NULL THEN [] ELSE relationships(p) END
              ) AS rawRels
            RETURN
              [node IN rawNodes | {
                id: coalesce(node.id, elementId(node)),
                name: node.name,
                type: head(labels(node))
              }] AS nodes,
              [rel IN [r IN rawRels WHERE r IS NOT NULL] | {
                sourceId: coalesce(startNode(rel).id, elementId(startNode(rel))),
                sourceName: startNode(rel).name,
                relation: type(rel),
                targetId: coalesce(endNode(rel).id, elementId(endNode(rel))),
                targetName: endNode(rel).name
              }] AS relationships
            """)
    List<GraphPathRow> findGlobalGraph();
}
