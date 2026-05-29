package com.transformer.graphrag.chat.service;

import com.transformer.graphrag.chat.dto.ChatChunk;
import com.transformer.graphrag.chat.dto.ChatRequest;
import com.transformer.graphrag.graph.dto.GraphView;
import com.transformer.graphrag.graph.dto.GraphViewLink;
import com.transformer.graphrag.graph.dto.GraphViewNode;
import com.transformer.graphrag.graph.model.GraphEdge;
import com.transformer.graphrag.graph.model.GraphNode;
import com.transformer.graphrag.graph.model.GraphSubgraph;
import com.transformer.graphrag.graph.service.GraphQueryService;
import com.transformer.graphrag.model.entity.ChatHistory;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.ChatSessionMapper;
import com.transformer.graphrag.user.service.ChatSessionService;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    @Test
    void shouldHandleSmallTalkWithoutQueryingGraph() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        when(deepSeekClient.streamCompletion(anyString(), anyString()))
                .thenReturn(Flux.just("你好，我是变压器状态诊断助手。"));
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(promptAssembler.buildSmallTalkPrompt("你是什么模型"))
                .thenReturn("SMALL_TALK_PROMPT");

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        List<ChatChunk> chunks = chatService.streamChat(
                new ChatRequest("你是什么模型", null, null)
        ).collectList().block();

        verifyNoInteractions(graphQueryService);
        verifyNoInteractions(chatSessionService);
        verify(deepSeekClient).streamCompletion(anyString(), anyString());
        verify(promptAssembler).buildSmallTalkPrompt("你是什么模型");

        assertThat(chunks).isNotNull();
        assertThat(chunks).extracting(ChatChunk::type)
                .containsExactly("status", "prompt", "token", "done");
        assertThat(chunks.get(2).data().toString()).contains("诊断助手");
    }

    @Test
    void shouldUseGraphRagWhenGraphContextExists() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        GraphSubgraph subgraph = new GraphSubgraph(
                List.of(
                        new GraphNode("1", "油温升高", "Monitor"),
                        new GraphNode("2", "过热故障", "Fault")
                ),
                List.of(
                        new GraphEdge("1", "油温升高", "INDICATES", "2", "过热故障")
                )
        );
        GraphView focusedGraphView = new GraphView(
                List.of(
                        new GraphViewNode("1", "油温升高", "Monitor"),
                        new GraphViewNode("2", "过热故障", "Fault")
                ),
                List.of(
                        new GraphViewLink("油温升高", "过热故障", "INDICATES")
                )
        );

        when(graphQueryService.findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("油温升高") && !keywords.contains("油温")
        ))).thenReturn(subgraph);
        when(graphQueryService.toFocusedGraphView(subgraph, List.of("油温升高")))
                .thenReturn(focusedGraphView);
        when(promptAssembler.buildDiagnosisPrompt(
                "油温升高时应关注什么问题",
                focusedGraphView
        ))
                .thenReturn("GRAPH_PROMPT");
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(deepSeekClient.streamCompletion("GRAPH_PROMPT", "油温升高时应关注什么问题"))
                .thenReturn(Flux.just("### 【异常概括】", "\n油温升高提示热异常风险。"));

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        List<ChatChunk> chunks = chatService.streamChat(
                new ChatRequest("油温升高时应关注什么问题", null, null)
        ).collectList().block();

        verify(graphQueryService).findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("油温升高") && !keywords.contains("油温")
        ));
        verify(promptAssembler).buildDiagnosisPrompt(
                "油温升高时应关注什么问题",
                focusedGraphView
        );
        verify(deepSeekClient).streamCompletion("GRAPH_PROMPT", "油温升高时应关注什么问题");

        assertThat(chunks).isNotNull();
        assertThat(chunks).extracting(ChatChunk::type)
                .containsExactly("status", "graph", "prompt", "token", "token", "done");
    }

    @Test
    void shouldPreferSpecificDomainKeywordOverBroadContainedKeyword() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        GraphSubgraph emptySubgraph = new GraphSubgraph(List.of(), List.of());
        when(graphQueryService.findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("油温升高") && !keywords.contains("油温")
        ))).thenReturn(emptySubgraph);
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(promptAssembler.buildGraphMissPrompt("主变压器出现油温升高时应关注哪些问题", List.of("油温升高")))
                .thenReturn("GRAPH_MISS_PROMPT");
        when(deepSeekClient.streamCompletion("GRAPH_MISS_PROMPT", "主变压器出现油温升高时应关注哪些问题"))
                .thenReturn(Flux.just("以下回答未检索到图谱依据，仅基于通用电气运维经验生成。"));

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        chatService.streamChat(new ChatRequest("主变压器出现油温升高时应关注哪些问题", null, null))
                .collectList()
                .block();

        verify(graphQueryService).findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("油温升高") && !keywords.contains("油温")
        ));
        verify(promptAssembler).buildGraphMissPrompt("主变压器出现油温升高时应关注哪些问题", List.of("油温升高"));
    }

    @Test
    void shouldUseLlmWithDisclaimerWhenDomainQuestionHasNoGraphMatch() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        GraphSubgraph emptySubgraph = new GraphSubgraph(List.of(), List.of());

        when(graphQueryService.findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("变压器声音") || keywords.contains("声音太大")
        ))).thenReturn(emptySubgraph);
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(promptAssembler.buildGraphMissPrompt("变压器声音太大是什么情况", List.of("变压器声音", "声音太大")))
                .thenReturn("GRAPH_MISS_PROMPT");
        when(deepSeekClient.streamCompletion("GRAPH_MISS_PROMPT", "变压器声音太大是什么情况"))
                .thenReturn(Flux.just(
                        "以下回答未检索到图谱依据，仅供参考。\n\n",
                        "变压器异响可能与机械振动、负载波动或冷却装置运行状态有关。"
                ));

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        List<ChatChunk> chunks = chatService.streamChat(
                new ChatRequest("变压器声音太大是什么情况", null, null)
        ).collectList().block();

        verify(graphQueryService).findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("变压器声音") || keywords.contains("声音太大")
        ));
        verify(promptAssembler).buildGraphMissPrompt("变压器声音太大是什么情况", List.of("变压器声音", "声音太大"));
        verify(deepSeekClient).streamCompletion("GRAPH_MISS_PROMPT", "变压器声音太大是什么情况");

        assertThat(chunks).isNotNull();
        assertThat(chunks).extracting(ChatChunk::type)
                .containsExactly("status", "graph", "prompt", "token", "token", "done");
        assertThat(chunks.get(3).data().toString()).contains("未检索到图谱依据");
    }

    @Test
    void shouldUseGeneralChatWhenNoDomainKeywordCanBeExtracted() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        when(promptAssembler.buildGeneralChatPrompt("帮我写一段自我介绍"))
                .thenReturn("GENERAL_CHAT_PROMPT");
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(deepSeekClient.streamCompletion("GENERAL_CHAT_PROMPT", "帮我写一段自我介绍"))
                .thenReturn(Flux.just("当然可以，下面是一段简洁的自我介绍。"));

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        List<ChatChunk> chunks = chatService.streamChat(
                new ChatRequest("帮我写一段自我介绍", null, null)
        ).collectList().block();

        verifyNoInteractions(graphQueryService);
        verify(promptAssembler).buildGeneralChatPrompt("帮我写一段自我介绍");
        verify(deepSeekClient).streamCompletion("GENERAL_CHAT_PROMPT", "帮我写一段自我介绍");

        assertThat(chunks).isNotNull();
        assertThat(chunks).extracting(ChatChunk::type)
                .containsExactly("status", "prompt", "token", "done");
        assertThat(chunks.get(2).data().toString()).contains("自我介绍");
    }

    @Test
    void shouldTreatTemperatureRiseAsDomainQuestion() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        GraphSubgraph emptySubgraph = new GraphSubgraph(List.of(), List.of());
        when(graphQueryService.findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("温度升高") && !keywords.contains("主变压器")
        ))).thenReturn(emptySubgraph);
        when(promptAssembler.buildGraphMissPrompt("主变压器温度升高什么问题", List.of("温度升高")))
                .thenReturn("GRAPH_MISS_PROMPT");
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(deepSeekClient.streamCompletion("GRAPH_MISS_PROMPT", "主变压器温度升高什么问题"))
                .thenReturn(Flux.just("以下回答未检索到图谱依据，仅供参考。"));

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        List<ChatChunk> chunks = chatService.streamChat(
                new ChatRequest("主变压器温度升高什么问题", null, null)
        ).collectList().block();

        verify(graphQueryService).findSubgraphWithinTwoHops(argThat(keywords ->
                keywords.contains("温度升高") && !keywords.contains("主变压器")
        ));
        verify(promptAssembler).buildGraphMissPrompt("主变压器温度升高什么问题", List.of("温度升高"));
        verify(deepSeekClient).streamCompletion("GRAPH_MISS_PROMPT", "主变压器温度升高什么问题");

        assertThat(chunks).isNotNull();
        assertThat(chunks).extracting(ChatChunk::type)
                .containsExactly("status", "graph", "prompt", "token", "done");
    }

    @Test
    void shouldPersistCompletedAnswerWhenUserIdIsAvailable() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        GraphSubgraph subgraph = new GraphSubgraph(
                List.of(
                        new GraphNode("1", "油温升高", "Monitor"),
                        new GraphNode("2", "过热故障", "Fault")
                ),
                List.of(
                        new GraphEdge("1", "油温升高", "INDICATES", "2", "过热故障")
                )
        );
        GraphView focusedGraphView = new GraphView(
                List.of(
                        new GraphViewNode("1", "油温升高", "Monitor"),
                        new GraphViewNode("2", "过热故障", "Fault")
                ),
                List.of(
                        new GraphViewLink("油温升高", "过热故障", "INDICATES")
                )
        );

        when(chatSessionService.ensureSessionForChat(1001L, null, "油温升高时应关注什么问题"))
                .thenReturn(2001L);
        when(graphQueryService.findSubgraphWithinTwoHops(any())).thenReturn(subgraph);
        when(graphQueryService.toFocusedGraphView(subgraph, List.of("油温升高")))
                .thenReturn(focusedGraphView);
        when(promptAssembler.buildDiagnosisPrompt(
                "油温升高时应关注什么问题",
                focusedGraphView
        ))
                .thenReturn("GRAPH_PROMPT");
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(deepSeekClient.streamCompletion("GRAPH_PROMPT", "油温升高时应关注什么问题"))
                .thenReturn(Flux.just("### 【异常概括】", "\n测试回答"));

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        List<ChatChunk> chunks = chatService.streamChat(
                new ChatRequest("油温升高时应关注什么问题", null, null),
                1001L
        ).collectList().block();

        verify(chatSessionService).ensureSessionForChat(1001L, null, "油温升高时应关注什么问题");
        verify(chatHistoryMapper).insert(argThat((ChatHistory history) ->
                history.getUserId().equals(1001L)
                        && history.getSessionId().equals(2001L)
                        && history.getQuestion().equals("油温升高时应关注什么问题")
                        && history.getAnswer().contains("测试回答")
        ));
        verify(chatSessionMapper).touchSession(2001L);

        assertThat(chunks).isNotNull();
        assertThat(chunks).extracting(ChatChunk::type)
                .containsSequence("status", "session", "graph", "prompt");
    }

    @Test
    void shouldNotPersistWhenModelReturnsNoAnswer() {
        GraphQueryService graphQueryService = mock(GraphQueryService.class);
        PromptAssembler promptAssembler = mock(PromptAssembler.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        ChatHistoryMapper chatHistoryMapper = mock(ChatHistoryMapper.class);
        ChatSessionMapper chatSessionMapper = mock(ChatSessionMapper.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        Executor executor = Runnable::run;

        when(chatSessionService.ensureSessionForChat(anyLong(), any(), anyString())).thenReturn(3001L);
        when(promptAssembler.buildGeneralChatPrompt("帮我润色一句话"))
                .thenReturn("GENERAL_PROMPT");
        when(deepSeekClient.getModel()).thenReturn("deepseek-chat");
        when(deepSeekClient.streamCompletion("GENERAL_PROMPT", "帮我润色一句话"))
                .thenReturn(Flux.empty());

        ChatService chatService = new ChatService(
                graphQueryService,
                promptAssembler,
                deepSeekClient,
                chatHistoryMapper,
                chatSessionMapper,
                chatSessionService,
                executor
        );

        chatService.streamChat(new ChatRequest("帮我润色一句话", null, null), 1001L)
                .collectList()
                .block();

        verify(chatHistoryMapper, never()).insert(any(ChatHistory.class));
        verify(chatSessionMapper, never()).touchSession(anyLong());
    }
}
