package com.transformer.graphrag.chat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.transformer.graphrag.chat.config.LlmProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class DeepSeekClient {

    private static final ParameterizedTypeReference<ServerSentEvent<String>> SSE_EVENT_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final WebClient webClient;
    private final LlmProperties properties;
    private final ObjectMapper objectMapper;

    public DeepSeekClient(WebClient llmWebClient,
                          LlmProperties properties,
                          ObjectMapper objectMapper) {
        this.webClient = llmWebClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public String getModel() {
        return StringUtils.hasText(properties.getModel()) ? properties.getModel() : "deepseek-chat";
    }

    public boolean isConfigured() {
        return properties.getApiKey() != null && !properties.getApiKey().isBlank()
                && !properties.getApiKey().equals("replace-with-real-key");
    }

    public Flux<String> streamCompletion(String systemPrompt, String userMessage) {
        if (!isConfigured()) {
            return Flux.just("未配置 LLM API Key，当前已完成图谱检索与 Prompt 组装。请填写 app.llm.api-key 后再接入真实大模型流式输出。");
        }

        Map<String, Object> payload = Map.of(
                "model", getModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userMessage)
                ),
                "stream", true,
                "temperature", 0.2
        );

        return webClient.post()
                .uri("/chat/completions")
                .headers(headers -> {
                    headers.setBearerAuth(properties.getApiKey());
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    headers.setAccept(List.of(MediaType.TEXT_EVENT_STREAM));
                })
                .bodyValue(payload)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .map(body -> new IllegalStateException("LLM API 调用失败: " + body)))
                .bodyToFlux(SSE_EVENT_TYPE)
                .map(ServerSentEvent::data)
                .filter(Objects::nonNull)
                .takeUntil("[DONE]"::equals)
                .filter(data -> !"[DONE]".equals(data))
                .flatMap(this::extractContentToken);
    }

    private Flux<String> extractContentToken(String rawChunk) {
        try {
            JsonNode root = objectMapper.readTree(rawChunk);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                return Flux.empty();
            }

            JsonNode delta = choices.get(0).path("delta");
            String content = delta.path("content").asText("");
            if (!StringUtils.hasText(content)) {
                return Flux.empty();
            }
            return Flux.just(content);
        } catch (Exception ex) {
            return Flux.error(new IllegalStateException("解析 LLM 流式响应失败", ex));
        }
    }
}
