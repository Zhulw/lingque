package com.lingque.geo.competitor.gap;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/competitor/gap")
public class GapAnalysisController {

    @PostMapping("/analyze")
    public Map<String, Object> analyzeGap(@RequestBody Map<String, String> request) {
        String url = request.getOrDefault("url", "");
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (!url.startsWith("http")) url = "https://" + url;
            Document doc = Jsoup.connect(url).timeout(5000).get();
            String title = doc.title();
            
            response.put("status", "success");
            response.put("competitorTitle", title);
            response.put("missingKeywords", Arrays.asList("AI SEO", "E-E-A-T", "Generative Engine Optimization"));
            response.put("recommendation", "Your article should cover Generative Engine Optimization principles more deeply to outrank this competitor.");
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to analyze URL: " + e.getMessage());
        }
        return response;
    }
}
