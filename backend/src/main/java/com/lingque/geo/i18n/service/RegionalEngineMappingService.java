package com.lingque.geo.i18n.service;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RegionalEngineMappingService {

    private static final Map<String, List<String>> REGION_ENGINE_MAP = new LinkedHashMap<>();
    private static final Map<String, List<String>> LANGUAGE_ENGINE_MAP = new LinkedHashMap<>();

    static {
        REGION_ENGINE_MAP.put("北美", Arrays.asList("chatgpt", "perplexity", "gemini", "copilot"));
        REGION_ENGINE_MAP.put("美国", Arrays.asList("chatgpt", "perplexity", "gemini", "copilot"));
        REGION_ENGINE_MAP.put("加拿大", Arrays.asList("chatgpt", "perplexity", "gemini", "copilot"));
        REGION_ENGINE_MAP.put("欧洲", Arrays.asList("gemini", "chatgpt", "copilot", "perplexity"));
        REGION_ENGINE_MAP.put("英国", Arrays.asList("gemini", "chatgpt", "copilot"));
        REGION_ENGINE_MAP.put("德国", Arrays.asList("gemini", "chatgpt", "copilot"));
        REGION_ENGINE_MAP.put("法国", Arrays.asList("gemini", "chatgpt", "copilot"));
        REGION_ENGINE_MAP.put("日本", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("韩国", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("东南亚", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("新加坡", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("中国", Arrays.asList("deepseek", "qwen", "doubao", "kimi"));
        REGION_ENGINE_MAP.put("中国大陆", Arrays.asList("deepseek", "qwen", "doubao", "kimi"));
        REGION_ENGINE_MAP.put("香港", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("台湾", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("澳大利亚", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("大洋洲", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("印度", Arrays.asList("gemini", "chatgpt", "perplexity"));
        REGION_ENGINE_MAP.put("南美", Arrays.asList("chatgpt", "gemini", "perplexity"));
        REGION_ENGINE_MAP.put("中东", Arrays.asList("gemini", "chatgpt", "perplexity"));

        LANGUAGE_ENGINE_MAP.put("zh", Arrays.asList("deepseek", "qwen", "doubao", "kimi"));
        LANGUAGE_ENGINE_MAP.put("zh-CN", Arrays.asList("deepseek", "qwen", "doubao", "kimi"));
        LANGUAGE_ENGINE_MAP.put("zh-TW", Arrays.asList("gemini", "chatgpt", "perplexity"));
        LANGUAGE_ENGINE_MAP.put("en", Arrays.asList("chatgpt", "perplexity", "gemini", "copilot"));
        LANGUAGE_ENGINE_MAP.put("ja", Arrays.asList("gemini", "chatgpt", "perplexity"));
        LANGUAGE_ENGINE_MAP.put("ko", Arrays.asList("gemini", "chatgpt", "perplexity"));
        LANGUAGE_ENGINE_MAP.put("es", Arrays.asList("chatgpt", "gemini", "perplexity"));
        LANGUAGE_ENGINE_MAP.put("fr", Arrays.asList("gemini", "chatgpt", "copilot"));
        LANGUAGE_ENGINE_MAP.put("de", Arrays.asList("gemini", "chatgpt", "copilot"));
        LANGUAGE_ENGINE_MAP.put("ru", Arrays.asList("gemini", "chatgpt"));
        LANGUAGE_ENGINE_MAP.put("ar", Arrays.asList("gemini", "chatgpt"));
        LANGUAGE_ENGINE_MAP.put("hi", Arrays.asList("gemini", "chatgpt"));
    }

    public List<String> getRecommendedEngines(String region, String locale) {
        List<String> result = new ArrayList<>();

        if (region != null && !region.isEmpty()) {
            for (Map.Entry<String, List<String>> entry : REGION_ENGINE_MAP.entrySet()) {
                if (region.contains(entry.getKey()) || entry.getKey().contains(region)) {
                    result.addAll(entry.getValue());
                    break;
                }
            }
        }

        if (result.isEmpty() && locale != null && !locale.isEmpty()) {
            String langPart = locale;
            if (locale.contains("-")) {
                langPart = locale.substring(0, locale.indexOf("-"));
            }

            if (LANGUAGE_ENGINE_MAP.containsKey(locale)) {
                result.addAll(LANGUAGE_ENGINE_MAP.get(locale));
            } else if (LANGUAGE_ENGINE_MAP.containsKey(langPart)) {
                result.addAll(LANGUAGE_ENGINE_MAP.get(langPart));
            }
        }

        if (result.isEmpty()) {
            result.addAll(Arrays.asList("chatgpt", "perplexity", "gemini"));
        }

        return result.stream().distinct().limit(4).toList();
    }

    public String getPrimaryEngine(String region, String locale) {
        List<String> engines = getRecommendedEngines(region, locale);
        return engines.isEmpty() ? "deepseek" : engines.get(0);
    }

    public List<RegionEngineInfo> getAllRegionEngineInfo() {
        List<RegionEngineInfo> result = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : REGION_ENGINE_MAP.entrySet()) {
            result.add(new RegionEngineInfo(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    public record RegionEngineInfo(String region, List<String> engines) {}
}