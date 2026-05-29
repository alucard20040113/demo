package com.transformer.graphrag.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.util.FileCopyUtils;

import java.io.InputStreamReader;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Slf4j
@Configuration
public class GraphDataBootstrap {

    @Bean
    public ApplicationRunner graphDataBootstrapRunner(
            Neo4jClient neo4jClient,
            @Value("${spring.neo4j.uri}") String neo4jUri
    ) {
        return args -> {
            try {
                if (!isBoltPortReachable(neo4jUri, Duration.ofMillis(800))) {
                    log.warn("Neo4j 未启动或 Bolt 端口不可达，已跳过图谱初始化。当前配置={}", neo4jUri);
                    return;
                }

                long nodeCount = neo4jClient.query("MATCH (n) RETURN count(n) AS total")
                        .fetchAs(Long.class)
                        .mappedBy((typeSystem, record) -> record.get("total").asLong())
                        .one()
                        .orElse(0L);

                if (nodeCount > 0) {
                    log.info("Neo4j 已存在图谱数据，跳过初始化。当前节点数={}", nodeCount);
                    return;
                }

                ClassPathResource resource = new ClassPathResource("db-scripts/transformer-kg-init.cypher");
                String cypher = FileCopyUtils.copyToString(
                        new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)
                );

                String[] statements = cypher.split(";");
                int executed = 0;
                for (String statement : statements) {
                    String trimmed = statement.trim();
                    if (trimmed.isBlank()) {
                        continue;
                    }
                    neo4jClient.query(trimmed).run();
                    executed++;
                }

                long seededNodes = neo4jClient.query("MATCH (n) RETURN count(n) AS total")
                        .fetchAs(Long.class)
                        .mappedBy((typeSystem, record) -> record.get("total").asLong())
                        .one()
                        .orElse(0L);
                log.info("Neo4j 图谱初始化完成，执行语句数={}，当前节点数={}", executed, seededNodes);
            } catch (Exception ex) {
                log.error("Neo4j 图谱初始化失败", ex);
            }
        };
    }

    private boolean isBoltPortReachable(String neo4jUri, Duration timeout) {
        try {
            URI uri = URI.create(neo4jUri);
            String host = uri.getHost();
            int port = uri.getPort();

            if (host == null || port <= 0) {
                log.warn("Neo4j URI 格式异常，跳过图谱初始化。当前配置={}", neo4jUri);
                return false;
            }

            try (Socket socket = new Socket()) {
                socket.connect(new java.net.InetSocketAddress(host, port), (int) timeout.toMillis());
                return true;
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
