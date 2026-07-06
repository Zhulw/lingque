package com.lingque.geo.visibility.scoring;

import com.lingque.geo.visibility.analyzer.CompetitorMentionAnalyzer;
import org.springframework.stereotype.Service;

@Service
public class VisibilityScoreService {

    public int scoreSingleResponse(
            boolean brandMentioned,
            boolean recommended,
            int mentionCount,
            Integer rankPosition,
            CompetitorMentionAnalyzer.CompetitorAnalyzeResult competitorResult
    ) {
        if (!brandMentioned) {
            return 0;
        }

        int score = 40;

        score += Math.min(10, mentionCount * 3);

        if (recommended) {
            score += 20;
        }

        if (rankPosition != null) {
            if (rankPosition == 1) {
                score += 20;
            } else if (rankPosition <= 3) {
                score += 12;
            } else {
                score += 6;
            }
        }

        int beforeBrandCount = 0;
        if (competitorResult != null && competitorResult.mentions() != null) {
            beforeBrandCount = (int) competitorResult.mentions().stream()
                    .filter(CompetitorMentionAnalyzer.CompetitorMention::beforeBrand)
                    .count();
        }

        score -= Math.min(20, beforeBrandCount * 10);

        return Math.max(0, Math.min(100, score));
    }
}
