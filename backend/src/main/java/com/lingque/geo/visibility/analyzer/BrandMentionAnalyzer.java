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

    /** 中国公司常见业务后缀（按长度降序，避免短后缀先匹配截断长后缀） */
    private static final List<String> BUSINESS_SUFFIXES = List.of(
            "信息技术", "网络科技", "数据科技", "信息科技", "生物科技",
            "技术", "科技", "集团", "汽车", "医疗", "教育",
            "中国", "国际", "控股", "服务", "投资", "金融",
            "通信", "医药", "餐饮", "实业", "置业", "发展",
            "数据", "网络", "信息", "智能"
    );

    private List<String> buildTerms(String brandName, List<String> aliases, String brandDomain) {
        Set<String> terms = new LinkedHashSet<>();

        addTerm(terms, brandName);

        if (brandName != null) {
            // 1. 剥离完整法律后缀
            String legalStripped = brandName
                    .replace("股份有限公司", "")
                    .replace("有限责任公司", "")
                    .replace("有限公司", "")
                    .trim();
            addTerm(terms, legalStripped);

            // 2. 对剥离法律后缀后的名称，再渐进式剥离常见业务后缀，生成更多匹配变体
            if (!legalStripped.isEmpty() && !legalStripped.equals(brandName)) {
                addSuffixVariants(terms, legalStripped);
            }
            // 3. 无论是否有法律后缀，都对原始名称尝试剥离业务后缀（处理无法律后缀的品牌名如"华为技术"）
            addSuffixVariants(terms, brandName);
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

    /** 对品牌名渐进式剥离常见业务后缀，生成多个匹配变体 */
    private void addSuffixVariants(Set<String> terms, String name) {
        String current = name.trim();
        // 对每个后缀逐一尝试剥离，每次剥离一个，记录所有中间结果
        for (String suffix : BUSINESS_SUFFIXES) {
            if (current.endsWith(suffix) && current.length() > suffix.length() + 1) {
                String shorter = current.substring(0, current.length() - suffix.length()).trim();
                if (shorter.length() >= 2) {
                    addTerm(terms, shorter);
                    // 递归剥离更多后缀（如"华为信息技术" -> "华为"）
                    addSuffixVariants(terms, shorter);
                }
            }
        }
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
