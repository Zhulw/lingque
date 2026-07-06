package com.lingque.geo.visibility.analyzer;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class BrandMentionAnalyzer {

    public BrandMentionResult analyze(String answer, String brandName, List<String> aliases, String brandDomain) {
        List<String> terms = buildTerms(brandName, aliases, brandDomain);

        int maxCount = 0;
        Integer firstPosition = null;

        for (String term : terms) {
            MatchStat stat = countTerm(answer, term);
            maxCount = Math.max(maxCount, stat.count());

            if (stat.firstPosition() != null) {
                if (firstPosition == null || stat.firstPosition() < firstPosition) {
                    firstPosition = stat.firstPosition();
                }
            }
        }

        return new BrandMentionResult(maxCount > 0, maxCount, firstPosition, terms);
    }

    private List<String> buildTerms(String brandName, List<String> aliases, String brandDomain) {
        Set<String> terms = new LinkedHashSet<>();

        addTerm(terms, brandName);

        if (brandName != null) {
            String shortName = brandName
                    .replace("有限公司", "")
                    .replace("股份有限公司", "")
                    .replace("有限责任公司", "")
                    .replace("数据科技", "")
                    .replace("信息技术", "")
                    .replace("网络科技", "")
                    .replace("科技", "")
                    .trim();
            addTerm(terms, shortName);
        }

        if (aliases != null) {
            for (String alias : aliases) {
                addTerm(terms, alias);
            }
        }

        if (brandDomain != null) {
            String domain = brandDomain
                    .replace("https://", "")
                    .replace("http://", "")
                    .replace("www.", "")
                    .trim();
            addTerm(terms, domain);
        }

        return new ArrayList<>(terms);
    }

    private void addTerm(Set<String> terms, String value) {
        if (value == null) {
            return;
        }

        String term = value.trim();
        if (term.length() < 2) {
            return;
        }

        terms.add(term);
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

    public record BrandMentionResult(
            boolean mentioned,
            int mentionCount,
            Integer firstPosition,
            List<String> matchedTerms
    ) {
    }
}
