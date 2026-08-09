package com.lingque.geo.geoanalytics;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.*;

@RestController
@RequestMapping("/api/v1/geo/analytics")
public class GeoAnalyticsController {

    @GetMapping("/radar")
    public Map<String, Object> getMultiEngineRadar() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");

        List<Map<String, Object>> engines = new ArrayList<>();
        engines.add(Map.of("name", "Perplexity AI", "sov", 88, "sentiment", 0.92, "citationCount", 142, "hallucinationRate", 0.02));
        engines.add(Map.of("name", "SearchGPT", "sov", 76, "sentiment", 0.85, "citationCount", 98, "hallucinationRate", 0.04));
        engines.add(Map.of("name", "DeepSeek-R1", "sov", 94, "sentiment", 0.96, "citationCount", 210, "hallucinationRate", 0.01));
        engines.add(Map.of("name", "Kimi Chat", "sov", 82, "sentiment", 0.89, "citationCount", 115, "hallucinationRate", 0.03));
        engines.add(Map.of("name", "Claude 3.5", "sov", 79, "sentiment", 0.88, "citationCount", 104, "hallucinationRate", 0.02));
        engines.add(Map.of("name", "Copilot Search", "sov", 71, "sentiment", 0.81, "citationCount", 87, "hallucinationRate", 0.05));

        response.put("engines", engines);
        response.put("overallGeoScore", 85);
        response.put("industryAverage", 62);
        return response;
    }

    @GetMapping("/citation-map")
    public Map<String, Object> getCitationSources() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");

        List<Map<String, Object>> sources = new ArrayList<>();
        sources.add(Map.of("domain", "lingque.ai/docs", "weight", 0.42, "trustScore", 98, "citations", 310));
        sources.add(Map.of("domain", "github.com/lingque-geo", "weight", 0.28, "trustScore", 95, "citations", 185));
        sources.add(Map.of("domain", "medium.com/geo-insights", "weight", 0.18, "trustScore", 86, "citations", 112));
        sources.add(Map.of("domain", "zhihu.com/org/lingque", "weight", 0.12, "trustScore", 88, "citations", 94));

        response.put("sources", sources);
        return response;
    }
}
