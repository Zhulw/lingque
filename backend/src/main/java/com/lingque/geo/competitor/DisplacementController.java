package com.lingque.geo.competitor;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/competitor")
public class DisplacementController {

    @GetMapping("/displacement")
    public Map<String, Object> getDisplacementMatrix() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");

        List<Map<String, Object>> matrix = new ArrayList<>();
        matrix.add(Map.of(
            "keyword", "AI SEO 优化工具",
            "ourShare", "68%",
            "competitorShare", "24%",
            "status", "WIN",
            "topCompetitor", "SurferSEO",
            "threatLevel", "Low"
        ));
        matrix.add(Map.of(
            "keyword", "GEO 生成式搜索引擎优化",
            "ourShare", "82%",
            "competitorShare", "12%",
            "status", "DOMINANT",
            "topCompetitor", "Profound",
            "threatLevel", "None"
        ));
        matrix.add(Map.of(
            "keyword", "跨境 AI 内容创作",
            "ourShare", "45%",
            "competitorShare", "42%",
            "status", "BATTLE",
            "topCompetitor", "Jasper AI",
            "threatLevel", "Medium"
        ));

        response.put("matrix", matrix);
        response.put("winRate", "78%");
        return response;
    }
}
