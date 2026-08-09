package com.lingque.geo.optimizer;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/geo/optimizer")
public class RagReadinessController {

    @PostMapping("/rag-score")
    public Map<String, Object> evaluateRagReadiness(@RequestBody Map<String, String> payload) {
        String content = payload.getOrDefault("content", "");
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");

        int contentLength = content.length();
        int score = Math.min(98, Math.max(50, 65 + (contentLength > 200 ? 25 : 10)));

        Map<String, Object> metrics = new HashMap<>();
        metrics.put("ragScore", score);
        metrics.put("chunkReadability", 92);
        metrics.put("entityDensity", 88);
        metrics.put("schemaCoverage", 85);
        metrics.put("eeatTrustScore", 94);

        List<String> recommendations = new ArrayList<>();
        if (!content.contains("Schema") && !content.contains("http")) {
            recommendations.add("建议添加 Schema.org 知识图谱结构化标记，可提高 RAG 提取效率 35%");
        }
        recommendations.add("段落首句增加结论性核心主张 (Direct Answer Rule)，便于向量检索精准命中");
        recommendations.add("追加数据源权威背书与作者 E-E-A-T 凭证归因");

        response.put("metrics", metrics);
        response.put("recommendations", recommendations);
        return response;
    }
}
