package com.transformer.graphrag.chat.service;

import com.transformer.graphrag.chat.dto.ChatChunk;
import com.transformer.graphrag.chat.dto.ChatRequest;
import com.transformer.graphrag.graph.dto.GraphView;
import com.transformer.graphrag.graph.model.GraphSubgraph;
import com.transformer.graphrag.graph.service.GraphQueryService;
import com.transformer.graphrag.model.entity.ChatHistory;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.ChatSessionMapper;
import com.transformer.graphrag.user.service.ChatSessionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;

@Slf4j
@Service
public class ChatService {

    private static final String SMALL_TALK_FALLBACK =
            "你好！我是基于知识图谱的变压器状态诊断助手。您可以输入“油温升高”或“介损异常”来测试诊断功能。";

    private static final Set<String> BROAD_CONTEXT_TERMS = Set.of(
            "主变压器",
            "变压器"
    );

    private static final Set<String> SMALL_TALK_TERMS = Set.of(
            "你是谁",
            "你是什么",
            "什么模型",
            "哪个模型",
            "介绍一下你自己",
            "你好",
            "您好",
            "hi",
            "hello"
    );

    private static final List<String> DOMAIN_TERMS = List.of(
            "温度异常升高",
            "温度升高",
            "油温异常升高",
            "油温升高",
            "变压器声音",
            "异音",
            "声音太大",
            "介损异常",
            "介损升高",
            "局部放电",
            "套管受潮",
            "绕组变形",
            "匝间短路",
            "绝缘老化",
            "铁芯过热",
            "多点接地",
            "接触不良",
            "机械卡涩",
            "冷却系统",
            "分接开关",
            "主变压器",
            "顶层油温",
            "绕组温度",
            "接地电流",
            "直流电阻",
            "频率响应",
            "绝缘电阻",
            "击穿电压",
            "微水含量",
            "电容量",
            "总烃",
            "渗漏油",
            "重瓦斯",
            "轻瓦斯",
            "油质",
            "油色",
            "瓦斯",
            "铁芯",
            "绕组",
            "套管",
            "绝缘",
            "过热",
            "放电",
            "介损",
            "油温",
            "冷却",
            "风扇",
            "油泵",
            "负荷",
            "DGA",
            "H2",
            "C2H2",
            "CO2",
            "CO"
    );

    private final GraphQueryService graphQueryService;
    private final PromptAssembler promptAssembler;
    private final DeepSeekClient deepSeekClient;
    private final ChatHistoryMapper chatHistoryMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final ChatSessionService chatSessionService;
    private final Executor chatHistoryExecutor;

    public ChatService(GraphQueryService graphQueryService,
                       PromptAssembler promptAssembler,
                       DeepSeekClient deepSeekClient,
                       ChatHistoryMapper chatHistoryMapper,
                       ChatSessionMapper chatSessionMapper,
                       ChatSessionService chatSessionService,
                       Executor chatHistoryExecutor) {
        this.graphQueryService = graphQueryService;
        this.promptAssembler = promptAssembler;
        this.deepSeekClient = deepSeekClient;
        this.chatHistoryMapper = chatHistoryMapper;
        this.chatSessionMapper = chatSessionMapper;
        this.chatSessionService = chatSessionService;
        this.chatHistoryExecutor = chatHistoryExecutor;
    }

    public Flux<ChatChunk> streamChat(ChatRequest request) {
        return streamChat(request, null);
    }

    public Flux<ChatChunk> streamChat(ChatRequest request, Long userId) {
        return Flux.defer(() -> {
            String userMessage = request.message().trim();
            Long resolvedSessionId = resolveSessionId(userId, request);
            log.info("收到用户提问文本: {}", userMessage);

            if (isSmallTalk(userMessage)) {
                log.info("检测到闲聊意图，跳过图谱检索，直接调用大模型进行自然语言引导。");
                return streamPromptOnlyReply(
                        "small_talk",
                        "识别为闲聊或身份咨询，返回自然语言引导。",
                        userId,
                        resolvedSessionId,
                        userMessage,
                        promptAssembler.buildSmallTalkPrompt(userMessage),
                        List.of(),
                        null
                );
            }

            List<String> keywords = extractDomainKeywords(request);
            log.info("提取到的有效电气实体/现象词: {}", keywords);

            if (keywords.isEmpty()) {
                log.info("未提取到可用于图谱检索的专业关键词，按普通对话处理，不展示图谱。");
                return streamPromptOnlyReply(
                        "general_chat",
                        "当前问题不走知识图谱链路，转为普通大模型对话。",
                        userId,
                        resolvedSessionId,
                        userMessage,
                        promptAssembler.buildGeneralChatPrompt(userMessage),
                        List.of(),
                        null
                );
            }

            log.info("正在查询图数据库，关键词: {}", keywords);
            GraphSubgraph subgraph = graphQueryService.findSubgraphWithinTwoHops(keywords);
            log.info("图谱检索完成，召回节点数量: {}，关系数量: {}", subgraph.nodes().size(), subgraph.edges().size());

            if (subgraph.nodes().isEmpty() || subgraph.edges().isEmpty()) {
                log.info("专业问题未命中知识图谱，切换为无图谱依据的大模型参考回答。");
                return streamPromptOnlyReply(
                        "graph_miss",
                        "当前未命中图谱链路，输出带免责声明的参考性回答。",
                        userId,
                        resolvedSessionId,
                        userMessage,
                        promptAssembler.buildGraphMissPrompt(userMessage, keywords),
                        keywords,
                        emptyGraphView()
                );
            }

            GraphView graphView = graphQueryService.toFocusedGraphView(subgraph, keywords);
            String prompt = safePrompt(promptAssembler.buildDiagnosisPrompt(userMessage, graphView));
            String modelName = safeModelName();
            log.info("最终组装完成的 GraphRAG Prompt:\n{}", prompt);
            log.info("开始调用大模型并开启流式返回，模型: {}", modelName);

            List<ChatChunk> prefixChunks = new ArrayList<>();
            prefixChunks.add(buildStatusChunk(
                    "graph_retrieved",
                    "已完成图谱检索，开始组装 GraphRAG 上下文。",
                    keywords
            ));
            if (resolvedSessionId != null) {
                prefixChunks.add(new ChatChunk("session", Map.of("sessionId", String.valueOf(resolvedSessionId))));
            }
            prefixChunks.add(new ChatChunk("graph", graphView));
            prefixChunks.add(new ChatChunk("prompt", Map.of(
                    "mode", "graph_rag",
                    "model", modelName,
                    "content", prompt
            )));

            return concatWithTokenStream(Flux.fromIterable(prefixChunks), userId, resolvedSessionId, userMessage, prompt);
        });
    }

    private Flux<ChatChunk> streamPromptOnlyReply(String step,
                                                  String statusMessage,
                                                  Long userId,
                                                  Long sessionId,
                                                  String userMessage,
                                                  String prompt,
                                                  List<String> keywords,
                                                  GraphView graphView) {
        String safePrompt = safePrompt(prompt);
        String modelName = safeModelName();
        log.info("当前请求进入 prompt-only 回复链路。step={}, keywords={}", step, keywords);
        log.info("最终组装完成的 Prompt:\n{}", safePrompt);
        log.info("开始调用大模型并开启流式返回，模型: {}", modelName);

        List<ChatChunk> prefixChunks = new ArrayList<>();
        prefixChunks.add(buildStatusChunk(step, statusMessage, keywords));
        if (sessionId != null) {
            prefixChunks.add(new ChatChunk("session", Map.of("sessionId", String.valueOf(sessionId))));
        }
        if (graphView != null) {
            prefixChunks.add(new ChatChunk("graph", graphView));
        }
        prefixChunks.add(new ChatChunk("prompt", Map.of(
                "mode", step,
                "model", modelName,
                "content", safePrompt
        )));

        return concatWithTokenStream(Flux.fromIterable(prefixChunks), userId, sessionId, userMessage, safePrompt);
    }

    private Flux<ChatChunk> concatWithTokenStream(Flux<ChatChunk> prefix,
                                                  Long userId,
                                                  Long sessionId,
                                                  String userMessage,
                                                  String prompt) {
        StringBuilder rawAnswer = new StringBuilder();
        StringBuilder normalizedAnswer = new StringBuilder();

        Flux<ChatChunk> tokenStream = deepSeekClient.streamCompletion(prompt, userMessage)
                .map(token -> {
                    rawAnswer.append(token);
                    String nextNormalized = normalizeAssistantMarkdown(rawAnswer.toString());
                    String delta = nextNormalized.substring(normalizedAnswer.length());
                    normalizedAnswer.setLength(0);
                    normalizedAnswer.append(nextNormalized);
                    return new ChatChunk("token", delta);
                })
                .filter(chunk -> StringUtils.hasText(String.valueOf(chunk.data())))
                .switchIfEmpty(Flux.just(new ChatChunk("token", "未收到大模型返回内容。")))
                .onErrorResume(ex -> {
                    log.error("大模型流式调用失败: {}", ex.getMessage(), ex);
                    return Flux.just(new ChatChunk("error", Map.of(
                            "message", ex.getMessage()
                    )));
                });

        return Flux.concat(
                prefix,
                tokenStream,
                Flux.just(new ChatChunk("done", Map.of("message", "stream completed")))
        ).doOnComplete(() -> persistChatHistoryAsync(userId, sessionId, userMessage, normalizedAnswer.toString()));
    }

    private ChatChunk buildStatusChunk(String step, String message, List<String> keywords) {
        return new ChatChunk("status", Map.of(
                "step", step,
                "message", message,
                "timestamp", LocalDateTime.now().toString(),
                "keywords", keywords
        ));
    }

    private Flux<ChatChunk> simpleReply(String step,
                                        String statusMessage,
                                        String replyMessage,
                                        List<String> keywords) {
        return Flux.just(
                buildStatusChunk(step, statusMessage, keywords),
                new ChatChunk("token", replyMessage),
                new ChatChunk("done", Map.of("message", "stream completed"))
        );
    }

    private GraphView emptyGraphView() {
        return new GraphView(List.of(), List.of());
    }

    private boolean isSmallTalk(String message) {
        String normalized = message.toLowerCase(Locale.ROOT);
        return SMALL_TALK_TERMS.stream()
                .map(term -> term.toLowerCase(Locale.ROOT))
                .anyMatch(normalized::contains);
    }

    private List<String> extractDomainKeywords(ChatRequest request) {
        StringBuilder source = new StringBuilder(request.message().trim());
        if (StringUtils.hasText(request.phenomenon())) {
            source.append(' ').append(request.phenomenon().trim());
        }

        String normalized = source.toString().toLowerCase(Locale.ROOT);
        Set<String> matchedKeywords = new LinkedHashSet<>();

        for (String term : DOMAIN_TERMS) {
            if (normalized.contains(term.toLowerCase(Locale.ROOT))) {
                matchedKeywords.add(term);
            }
        }

        return refineKeywords(List.copyOf(matchedKeywords));
    }

    private List<String> refineKeywords(List<String> keywords) {
        List<String> withoutBroadTerms = new ArrayList<>();
        for (String candidate : keywords) {
            if (!BROAD_CONTEXT_TERMS.contains(candidate)) {
                withoutBroadTerms.add(candidate);
            }
        }

        List<String> baseline = withoutBroadTerms.isEmpty() ? keywords : withoutBroadTerms;
        List<String> refined = new ArrayList<>();

        for (String candidate : baseline) {
            boolean coveredByLongerTerm = baseline.stream()
                    .anyMatch(other -> !other.equals(candidate) && other.contains(candidate));
            if (!coveredByLongerTerm) {
                refined.add(candidate);
            }
        }

        return refined.isEmpty() ? List.copyOf(baseline) : List.copyOf(refined);
    }

    private String normalizeAssistantMarkdown(String content) {
        if (!StringUtils.hasText(content)) {
            return "";
        }

        String normalized = content
                .replace("\r\n", "\n")
                .replaceAll("(?<!\\n)###\\s*", "\n\n### ")
                .replaceAll("([^\n])###\\s*", "$1\n\n### ")
                .replaceAll("(###\\s*【[^】]+】)(?!\\n\\n)", "$1\n\n")
                .replaceAll("(?m)^(\\s*)-\\s*(\\S)", "$1- $2")
                .replaceAll("(?m)^(\\s*)(\\d+)\\.\\s*(\\S)", "$1$2. $3")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();

        normalized = normalized.replaceAll("([。；：])\\s*-(\\s*[\\u4e00-\\u9fa5])", "$1\n- $2");
        normalized = normalized.replaceAll("(?<!\\n)(-\\s*[^\\n-]{2,24})(?=-\\s*[\\u4e00-\\u9fa5])", "$1\n");
        return normalized;
    }

    private String safePrompt(String prompt) {
        return StringUtils.hasText(prompt) ? prompt : "请使用中文回复。";
    }

    private String safeModelName() {
        String modelName = deepSeekClient.getModel();
        return StringUtils.hasText(modelName) ? modelName : "deepseek-chat";
    }

    private Long resolveSessionId(Long userId, ChatRequest request) {
        if (userId == null) {
            return null;
        }
        Long sessionId = parseSessionId(request.sessionId());
        return chatSessionService.ensureSessionForChat(userId, sessionId, request.message());
    }

    private Long parseSessionId(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            return null;
        }
        return Long.valueOf(sessionId.trim());
    }

    private void persistChatHistoryAsync(Long userId, Long sessionId, String question, String answer) {
        if (userId == null || !StringUtils.hasText(question) || !StringUtils.hasText(answer)) {
            return;
        }

        chatHistoryExecutor.execute(() -> {
            try {
                chatHistoryMapper.insert(ChatHistory.builder()
                        .userId(userId)
                        .sessionId(sessionId)
                        .question(question)
                        .answer(answer)
                        .createTime(LocalDateTime.now())
                        .build());
                if (sessionId != null) {
                    chatSessionMapper.touchSession(sessionId);
                }
                log.info("聊天记录已异步落库，userId={}", userId);
            } catch (Exception ex) {
                log.error("聊天记录异步落库失败，userId={}", userId, ex);
            }
        });
    }
}
