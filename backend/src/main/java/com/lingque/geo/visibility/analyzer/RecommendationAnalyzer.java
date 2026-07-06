package com.lingque.geo.visibility.analyzer;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RecommendationAnalyzer {

    private static final List<String> RECOMMEND_WORDS = List.of(
            "推荐", "首选", "优先", "值得考虑", "适合", "更适合",
            "优势", "表现较好", "表现突出", "可以考虑", "建议选择"
    );

    public boolean isRecommended(String answer, Integer brandFirstPosition) {
        if (answer == null || answer.isBlank() || brandFirstPosition == null) {
            return false;
        }

        int start = Math.max(0, brandFirstPosition - 100);
        int end = Math.min(answer.length(), brandFirstPosition + 160);
        String window = answer.substring(start, end);

        for (String word : RECOMMEND_WORDS) {
            if (window.contains(word)) {
                return true;
            }
        }

        return false;
    }
}
