package com.lingque.geo.visibility.util;

import java.net.IDN;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 从 AI 回答中提取可审计的 HTTP(S) 来源。
 */
@Component
public class VisibilitySourceExtractor {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "https?://[^\\s\"<>{}|\\\\^`\\[\\]，。；：！？、（）【】《》“”‘’]+",
            Pattern.CASE_INSENSITIVE
    );
    private static final int MAX_SOURCES_PER_RESPONSE = 20;

    public List<ExtractedSource> extract(String answer, String brandDomain) {
        if (!StringUtils.hasText(answer)) {
            return List.of();
        }

        String ownedDomain = normalizeDomain(brandDomain);
        Map<String, ExtractedSource> sources = new LinkedHashMap<>();
        Matcher matcher = URL_PATTERN.matcher(answer);

        while (matcher.find() && sources.size() < MAX_SOURCES_PER_RESPONSE) {
            String rawUrl = stripTrailingPunctuation(matcher.group());
            ExtractedSource source = parse(rawUrl, ownedDomain);
            if (source != null) {
                sources.putIfAbsent(source.normalizedUrl(), source);
            }
        }

        return new ArrayList<>(sources.values());
    }

    private ExtractedSource parse(String rawUrl, String ownedDomain) {
        try {
            URI uri = URI.create(rawUrl).normalize();
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                return null;
            }

            String domain = normalizeDomain(uri.getHost());
            if (!StringUtils.hasText(domain)) {
                return null;
            }

            int port = uri.getPort();
            boolean defaultPort = port == -1
                    || ("http".equals(scheme) && port == 80)
                    || ("https".equals(scheme) && port == 443);

            String path = StringUtils.hasText(uri.getRawPath()) ? uri.getRawPath() : "/";
            URI normalized = new URI(
                    scheme,
                    null,
                    domain,
                    defaultPort ? -1 : port,
                    path,
                    uri.getRawQuery(),
                    null
            );

            boolean owned = StringUtils.hasText(ownedDomain)
                    && (domain.equals(ownedDomain) || domain.endsWith("." + ownedDomain));

            return new ExtractedSource(rawUrl, normalized.toASCIIString(), domain, owned);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String normalizeDomain(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }

        String candidate = value.trim();
        try {
            if (candidate.contains("://")) {
                candidate = URI.create(candidate).getHost();
            } else {
                candidate = candidate.split("/", 2)[0].split(":", 2)[0];
            }
            if (!StringUtils.hasText(candidate)) {
                return null;
            }
            String ascii = IDN.toASCII(candidate, IDN.USE_STD3_ASCII_RULES)
                    .toLowerCase(Locale.ROOT);
            return ascii.startsWith("www.") ? ascii.substring(4) : ascii;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String stripTrailingPunctuation(String value) {
        String result = value;
        while (!result.isEmpty()) {
            char last = result.charAt(result.length() - 1);
            if (".,;:!?)]}，。；：！？）】》".indexOf(last) < 0) {
                break;
            }
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    public record ExtractedSource(
            String sourceUrl,
            String normalizedUrl,
            String domain,
            boolean owned
    ) {
    }
}
