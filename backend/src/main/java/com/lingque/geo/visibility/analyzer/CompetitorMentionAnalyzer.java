package com.lingque.geo.visibility.analyzer;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class CompetitorMentionAnalyzer {

    public CompetitorAnalyzeResult analyze(String answer, List<String> competitors, Integer brandFirstPosition) {
        List<CompetitorMention> mentions = new ArrayList<>();

        if (competitors == null || competitors.isEmpty()) {
            return new CompetitorAnalyzeResult(mentions);
        }

        for (String competitor : competitors) {
            String name = normalizeName(competitor);
            if (name == null) {
                continue;
            }

            MatchStat stat = countTerm(answer, name);
            if (stat.count() <= 0) {
                continue;
            }

            boolean beforeBrand = brandFirstPosition == null
                    || stat.firstPosition() != null && stat.firstPosition() < brandFirstPosition;

            mentions.add(new CompetitorMention(
                    name,
                    stat.count(),
                    stat.firstPosition(),
                    beforeBrand
            ));
        }

        return new CompetitorAnalyzeResult(mentions);
    }

    private String normalizeName(String value) {
        if (value == null) {
            return null;
        }

        String name = value.trim();
        return name.length() < 2 ? null : name;
    }

    private MatchStat countTerm(String text, String term) {
        if (text == null || text.isBlank() || term == null || term.isBlank()) {
            return new MatchStat(0, null);
        }

        String source = text.toLowerCase(Locale.ROOT);
        String target = term.toLowerCase(Locale.ROOT);

        int count = 0;
        Integer first = null;
        int index = source.indexOf(target);

        while (index >= 0) {
            count++;
            if (first == null) {
                first = index;
            }
            index = source.indexOf(target, index + target.length());
        }

        return new MatchStat(count, first);
    }

    private record MatchStat(int count, Integer firstPosition) {
    }

    public record CompetitorAnalyzeResult(
            List<CompetitorMention> mentions
    ) {
    }

    public record CompetitorMention(
            String name,
            int mentionCount,
            Integer firstPosition,
            boolean beforeBrand
    ) {
    }
}
