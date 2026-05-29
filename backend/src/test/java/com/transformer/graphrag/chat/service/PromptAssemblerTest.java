package com.transformer.graphrag.chat.service;

import com.transformer.graphrag.graph.dto.GraphView;
import com.transformer.graphrag.graph.dto.GraphViewLink;
import com.transformer.graphrag.graph.dto.GraphViewNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PromptAssemblerTest {

    private final PromptAssembler promptAssembler = new PromptAssembler();

    @Test
    void shouldBuildDiagnosisPromptWhenGraphContextExists() {
        GraphView graphView = new GraphView(
                List.of(
                        new GraphViewNode("1", "油温升高", "Monitor"),
                        new GraphViewNode("2", "过热故障", "Fault"),
                        new GraphViewNode("3", "检查负荷与冷却系统", "Maintenance")
                ),
                List.of(
                        new GraphViewLink("油温升高", "过热故障", "INDICATES"),
                        new GraphViewLink("过热故障", "检查负荷与冷却系统", "RECOMMENDS")
                )
        );

        String prompt = promptAssembler.buildDiagnosisPrompt(
                "主变压器出现油温升高时应关注哪些问题",
                graphView
        );

        assertThat(prompt).contains("当前系统已经从知识图谱中检索到真实诊断链路");
        assertThat(prompt).contains("### 【异常概括】");
        assertThat(prompt).contains("### 【候选故障】");
        assertThat(prompt).contains("### 【诊断依据】");
        assertThat(prompt).contains("### 【建议措施】");
        assertThat(prompt).contains("油温升高");
        assertThat(prompt).contains("过热故障");
        assertThat(prompt).contains("检查负荷与冷却系统");
        assertThat(prompt).doesNotContain("节点[");
        assertThat(prompt).doesNotContain("INDICATES");
        assertThat(prompt).contains("指示");
    }

    @Test
    void shouldBuildGraphMissPromptWithStrongDisclaimer() {
        String prompt = promptAssembler.buildGraphMissPrompt(
                "变压器声音太大是什么情况",
                List.of("变压器声音", "声音")
        );

        assertThat(prompt).contains("未检索到图谱依据");
        assertThat(prompt).contains("不能替代现场试验和人工排查");
        assertThat(prompt).contains("如需形成可追溯的图谱推理结论");
        assertThat(prompt).contains("变压器声音、声音");
        assertThat(prompt).contains("输出必须压缩为 2 个自然段");
        assertThat(prompt).contains("总字数尽量控制在 120 到 180 字之间");
    }

    @Test
    void shouldBuildSmallTalkPromptForIdentityQuestions() {
        String prompt = promptAssembler.buildSmallTalkPrompt("你是什么模型");

        assertThat(prompt).contains("当前用户是在闲聊");
        assertThat(prompt).contains("油温升高");
        assertThat(prompt).contains("局部放电");
        assertThat(prompt).contains("不要进入诊断姿态");
    }
}
