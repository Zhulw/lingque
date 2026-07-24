package com.lingque.geo.crawler.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.crawler.entity.CrawlerResultEntity;
import com.lingque.geo.crawler.mapper.CrawlerResultMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SourceTrackingService {

    private final CrawlerResultMapper resultMapper;
    private final ObjectMapper objectMapper;
    private final TenantGuard tenantGuard;

    public SourceTrackingService(CrawlerResultMapper resultMapper, ObjectMapper objectMapper, TenantGuard tenantGuard) {
        this.resultMapper = resultMapper;
        this.objectMapper = objectMapper;
        this.tenantGuard = tenantGuard;
    }

    public SourceAnalysisResponse analyzeSources(Long taskId) {
        Long tenantId = tenantGuard.requireTenantId();
        
        List<CrawlerResultEntity> results = resultMapper.selectList(
                new LambdaQueryWrapper<CrawlerResultEntity>()
                        .eq(CrawlerResultEntity::getTaskId, taskId)
                        .eq(CrawlerResultEntity::getTenantId, tenantId)
                        .eq(CrawlerResultEntity::getDeleted, 0)
        );

        Map<String, SourceDetail> sourceMap = new LinkedHashMap<>();
        
        for (CrawlerResultEntity result : results) {
            if (result.sourceUrls != null && !result.sourceUrls.isEmpty()) {
                List<String> urls = parseSourceUrls(result.sourceUrls);
                for (String url : urls) {
                    String domain = extractDomain(url);
                    SourceDetail detail = sourceMap.computeIfAbsent(domain, k -> new SourceDetail());
                    detail.totalMentions++;
                    detail.urls.add(url);
                    if (!detail.providers.contains(result.provider)) {
                        detail.providers.add(result.provider);
                    }
                    if (Boolean.TRUE.equals(result.brandMentioned)) {
                        detail.brandRelatedCount++;
                    }
                }
            }
        }

        List<SourceItem> sourceItems = sourceMap.entrySet().stream()
                .map(entry -> new SourceItem(
                        entry.getKey(),
                        entry.getValue().totalMentions,
                        entry.getValue().brandRelatedCount,
                        entry.getValue().providers,
                        entry.getValue().urls.stream().distinct().limit(5).collect(Collectors.toList())
                ))
                .sorted((a, b) -> Integer.compare(b.totalMentions(), a.totalMentions()))
                .collect(Collectors.toList());

        int totalSources = sourceItems.size();
        int totalMentions = sourceItems.stream().mapToInt(SourceItem::totalMentions).sum();
        int brandRelatedSources = (int) sourceItems.stream().filter(s -> s.brandRelatedCount() > 0).count();

        return new SourceAnalysisResponse(totalSources, totalMentions, brandRelatedSources, sourceItems);
    }

    public List<SourceTrendResponse> getSourceTrend(Long tenantId, int days) {
        if (tenantId == null) {
            tenantId = tenantGuard.requireTenantId();
        }
        List<Map<String, Object>> rows = resultMapper.querySourceTrend(tenantId, days);
        
        Map<String, SourceTrendResponse> trendMap = new LinkedHashMap<>();
        
        for (Map<String, Object> row : rows) {
            String date = String.valueOf(row.get("date"));
            int mentionCount = ((Number) row.get("mention_count")).intValue();
            int sourceCount = ((Number) row.get("source_count")).intValue();
            
            trendMap.put(date, new SourceTrendResponse(date, mentionCount, sourceCount));
        }
        
        return new ArrayList<>(trendMap.values());
    }

    private List<String> parseSourceUrls(String sourceUrls) {
        try {
            return objectMapper.readValue(sourceUrls, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Arrays.asList(sourceUrls.split(","));
        }
    }

    private String extractDomain(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            return u.getHost().toLowerCase();
        } catch (Exception e) {
            return url;
        }
    }

    public record SourceAnalysisResponse(
            int totalSources,
            int totalMentions,
            int brandRelatedSources,
            List<SourceItem> sources
    ) {}

    public record SourceItem(
            String domain,
            int totalMentions,
            int brandRelatedCount,
            List<String> providers,
            List<String> sampleUrls
    ) {}

    public record SourceTrendResponse(
            String date,
            int mentionCount,
            int sourceCount
    ) {}

    private static class SourceDetail {
        int totalMentions = 0;
        int brandRelatedCount = 0;
        List<String> providers = new ArrayList<>();
        List<String> urls = new ArrayList<>();
    }
}