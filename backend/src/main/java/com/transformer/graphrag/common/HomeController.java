package com.transformer.graphrag.common;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return """
                <!DOCTYPE html>
                <html lang="zh-CN">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Transformer GraphRAG Backend</title>
                    <style>
                        body {
                            margin: 0;
                            font-family: "MiSans", "PingFang SC", "Microsoft YaHei", sans-serif;
                            background: linear-gradient(180deg, #f5f8fc 0%, #edf2f8 100%);
                            color: #24364c;
                        }
                        .page {
                            max-width: 900px;
                            margin: 0 auto;
                            padding: 56px 24px;
                        }
                        .card {
                            background: rgba(255,255,255,0.96);
                            border: 1px solid #e4ebf3;
                            border-radius: 24px;
                            padding: 28px 30px;
                            box-shadow: 0 24px 48px rgba(32,46,68,0.08);
                        }
                        h1 {
                            margin: 0 0 12px;
                            font-size: 30px;
                        }
                        p {
                            margin: 0 0 16px;
                            color: #607084;
                            line-height: 1.8;
                        }
                        .badge {
                            display: inline-block;
                            margin-bottom: 16px;
                            padding: 6px 12px;
                            border-radius: 999px;
                            background: #eef4ff;
                            color: #2f6ff2;
                            font-size: 12px;
                            font-weight: 700;
                        }
                        ul {
                            margin: 18px 0 0;
                            padding-left: 20px;
                            color: #425166;
                            line-height: 1.9;
                        }
                        code {
                            padding: 2px 8px;
                            border-radius: 999px;
                            background: #f2f5fa;
                            color: #35507b;
                        }
                    </style>
                </head>
                <body>
                    <main class="page">
                        <section class="card">
                            <div class="badge">GraphRAG Backend Online</div>
                            <h1>变压器状态诊断 GraphRAG 后端已启动</h1>
                            <p>该服务负责知识图谱检索、RAG Prompt 组装、DeepSeek 流式问答、用户认证与后台管理接口。</p>
                            <ul>
                                <li>前端入口：<code>http://127.0.0.1:5173/login</code></li>
                                <li>聊天接口：<code>POST /api/chat</code></li>
                                <li>全局图谱：<code>GET /api/graph/global</code></li>
                                <li>管理员大盘：<code>GET /api/admin/dashboard/stats</code></li>
                            </ul>
                        </section>
                    </main>
                </body>
                </html>
                """;
    }
}
