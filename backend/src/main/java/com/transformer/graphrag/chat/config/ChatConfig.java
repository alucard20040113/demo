package com.transformer.graphrag.chat.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties(LlmProperties.class)
public class ChatConfig {

    @Bean
    public WebClient llmWebClient(WebClient.Builder builder, LlmProperties properties) {
        return builder
                .baseUrl(properties.getBaseUrl())
                .build();
    }
}
