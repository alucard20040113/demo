package com.transformer.graphrag.chat.service;

import com.transformer.graphrag.graph.dto.GraphView;
import com.transformer.graphrag.graph.dto.GraphViewLink;
import com.transformer.graphrag.graph.dto.GraphViewNode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class PromptAssembler {

    public String buildDiagnosisPrompt(String message, GraphView graphView) {
        return """
                你是一个高度专业、基于知识图谱的变压器状态诊断助手。安全是底线，绝不伪造依据。

                当前系统已经从知识图谱中检索到真实诊断链路，你必须严格基于下方图谱上下文完成推理。
                绝对禁止任何开场白、客套话或额外免责声明。
                你只能引用图谱上下文中实际出现的节点和关系，不要自行扩展到未出现的部件、故障或检修措施。
                不要输出任何英文内部 ID、括号代码、下划线路径、elementId，或类似 transformer-main、fault-lead-overheat 的技术标识。
                候选故障最多列 4 条，只保留与用户现象直接相关、且能被图谱链路直接支撑的故障。
                建议措施最多列 4 条，优先使用图谱中已有的检修措施、检测方法或排查方向。
                【诊断依据】只需要说明最关键的 2 到 4 条推理链，不要把整张图谱逐节点展开。

                【格式红线】
                在输出任何 ### 【标题】 之前和之后，必须、绝对要保留至少一个完整的空行。

                【列表红线】
                输出候选故障和建议措施时，必须逐行输出，统一使用 - 列表语法，绝对禁止将多项内容连写在同一行。

                你必须严格使用以下 Markdown 格式输出，不要改动标题：

                ### 【异常概括】
                (一两句话概括现象)

                ### 【候选故障】
                - (列出图谱指向的故障)

                ### 【诊断依据】
                (解释图谱推导路径，并点明关联节点和关系)

                ### 【建议措施】
                - (输出状态等级和检修措施)

                用户问题：
                %s

                图谱上下文：
                %s
                """.formatted(message.trim(), buildGraphContext(graphView));
    }

    public String buildGraphMissPrompt(String message, List<String> keywords) {
        String keywordText = keywords == null || keywords.isEmpty()
                ? "未识别到稳定的专业关键词"
                : String.join("、", keywords);

        return """
                你是一个专业的变压器状态诊断助手。

                当前用户提出的是专业技术问题，但系统在知识图谱库中未检索到可用于支撑推理的诊断链路。
                你可以基于通用电气运维常识给出“参考性解释”，但必须严格遵守以下约束：

                1. 回复开头必须明确写出：
                “以下回答未检索到图谱依据，仅基于通用电气运维经验生成，不能替代现场试验和人工排查。”

                2. 不得伪装成已经命中图谱，不得声称“图谱显示”“图谱表明”。
                3. 不得编造具体监测值、试验结果、故障链路。
                4. 允许给出常见可能原因、排查方向、风险提醒，但语气必须克制。
                5. 输出必须压缩为 2 个自然段，总字数尽量控制在 120 到 180 字之间，不使用 ### 四段式 Markdown 模板，也不要写成项目符号列表。
                6. 第一段只做“审慎结论 + 1到2个最可能方向”，不要展开过多背景知识。
                7. 第二段只保留“优先检查建议 + 风险提醒”，避免长篇铺陈。
                8. 结尾必须补一句：
                “如需形成可追溯的图谱推理结论，请补充更具体的异常现象、监测量或试验结果。”

                用户问题：
                %s

                已提取专业关键词：
                %s
                """.formatted(message.trim(), keywordText);
    }

    public String buildSmallTalkPrompt(String message) {
        return """
                你是一个友好的 GraphRAG 变压器状态诊断助手。

                当前用户是在闲聊、问候，或者询问你的身份与用途。
                这类回答不要进入诊断姿态，不要提图谱检索失败，也不要输出结构化故障模板。

                你的回复要求：
                1. 用自然中文简单介绍自己。
                2. 说明你擅长处理变压器异常现象问答。
                3. 给出 1 到 2 个具体示例提问，例如“油温升高”“介损异常”“局部放电”。
                4. 回复保持简洁，不超过 4 句话。

                用户输入：
                %s
                """.formatted(message.trim());
    }

    public String buildGeneralChatPrompt(String message) {
        return """
                你是一个专业但友好的 AI 助手，同时也是一个变压器状态诊断系统中的对话入口。

                当前用户的提问不属于明确的变压器专业诊断问题，因此本次回复不涉及知识图谱检索。
                你的任务是：
                1. 直接回答用户当前的问题；
                2. 语气自然，不要假装调用了图谱；
                3. 如果合适，可以顺带一句提醒：如需变压器诊断，可继续描述异常现象、监测量或试验结果；
                4. 回复保持简洁清楚，使用中文。

                用户输入：
                %s
                """.formatted(message.trim());
    }

    public String buildGraphContext(GraphView graphView) {
        String nodeLines = graphView.nodes().stream()
                .map(this::formatNode)
                .collect(Collectors.joining("\n"));

        String edgeLines = graphView.links().stream()
                .map(this::formatEdge)
                .collect(Collectors.joining("\n"));

        String safeNodeLines = nodeLines.isBlank() ? "- 无匹配节点" : nodeLines;
        String safeEdgeLines = edgeLines.isBlank() ? "- 无匹配关系" : edgeLines;

        return """
                图谱节点：
                %s

                图谱关系：
                %s
                """.formatted(safeNodeLines, safeEdgeLines).trim();
    }

    private String formatNode(GraphViewNode node) {
        return "- %s（%s）".formatted(node.name(), toCategoryLabel(node.category()));
    }

    private String formatEdge(GraphViewLink edge) {
        return "- %s -> %s（%s）".formatted(edge.source(), edge.target(), toRelationLabel(edge.relation()));
    }

    private String toCategoryLabel(String category) {
        return switch (category) {
            case "Transformer", "Equipment" -> "设备";
            case "Component" -> "部件";
            case "Fault" -> "故障";
            case "Phenomenon", "Symptom" -> "现象";
            case "Monitor", "Indicator" -> "监测量";
            case "Maintenance" -> "检修措施";
            case "TestMethod" -> "检测方法";
            default -> "知识节点";
        };
    }

    private String toRelationLabel(String relation) {
        return switch (relation) {
            case "CONTAINS" -> "包含";
            case "POSSIBLE_FAULT" -> "可能故障";
            case "MANIFESTS_AS" -> "表现为";
            case "INDICATES" -> "指示";
            case "USES_TEST" -> "检测方法";
            case "RECOMMENDS" -> "建议措施";
            default -> relation;
        };
    }
}
