package com.lingque.geo.shopping.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.shopping.entity.AiShoppingTrackingEntity;
import com.lingque.geo.shopping.mapper.AiShoppingTrackingMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AiShoppingTrackingService {

    private static final Logger log = LoggerFactory.getLogger(AiShoppingTrackingService.class);

    private final AiShoppingTrackingMapper trackingMapper;
    private final AiGateway aiGateway;
    private final TenantGuard tenantGuard;

    private static final List<String> SUPPORTED_PLATFORMS = Arrays.asList(
            "chatgpt_shopping", "amazon_rufus", "bing_chat_shopping", "google_shopping"
    );

    public AiShoppingTrackingService(AiShoppingTrackingMapper trackingMapper,
                                     AiGateway aiGateway,
                                     TenantGuard tenantGuard) {
        this.trackingMapper = trackingMapper;
        this.aiGateway = aiGateway;
        this.tenantGuard = tenantGuard;
    }

    public TrackingResultResponse trackShoppingSearch(TrackingRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

        List<TrackingItem> results = new ArrayList<>();

        for (String platform : request.platforms()) {
            if (!SUPPORTED_PLATFORMS.contains(platform)) {
                continue;
            }

            for (String keyword : request.keywords()) {
                try {
                    TrackingItem item = performTracking(tenantId, platform, keyword, request.brandName());
                    results.add(item);
                    saveTrackingResult(tenantId, item);
                } catch (Exception e) {
                    log.warn("跟踪平台 {} 关键词 {} 失败", platform, keyword, e);
                    results.add(new TrackingItem(platform, keyword, request.brandName(),
                            false, 0, "error", e.getMessage()));
                }
            }
        }

        long appearedCount = results.stream().filter(TrackingItem::appeared).count();
        long totalCount = results.size();
        double visibilityRate = totalCount > 0 ? (appearedCount * 100.0 / totalCount) : 0;

        return new TrackingResultResponse(results, (long) appearedCount, totalCount, visibilityRate);
    }

    private TrackingItem performTracking(Long tenantId, String platform, String keyword, String brandName) {
        String providerCode = getProviderForPlatform(platform);
        if (providerCode == null) {
            return new TrackingItem(platform, keyword, brandName, false, 0, "no_provider", "未配置对应引擎");
        }

        String shoppingPrompt = String.format(
                "作为购物助手，请搜索并推荐与'%s'相关的产品。请列出推荐的品牌和产品，并说明推荐理由。",
                keyword
        );

        try {
            AiChatRequest request = new AiChatRequest(
                    null,
                    shoppingPrompt,
                    null,
                    AiScenario.CRAWLER,
                    UUID.randomUUID().toString(),
                    null
            );

            AiChatResponse response = aiGateway.invoke(tenantId, AiScenario.CRAWLER, request, providerCode);
            String answer = response.answer();

            boolean appeared = answer.toLowerCase().contains(brandName.toLowerCase());
            int position = appeared ? findBrandPosition(answer, brandName) : 0;
            String mentionType = appeared ? classifyMentionType(answer, brandName) : "none";

            return new TrackingItem(platform, keyword, brandName, appeared, position, mentionType, null);
        } catch (Exception e) {
            log.warn("调用AI引擎失败: {}", e.getMessage());
            return new TrackingItem(platform, keyword, brandName, false, 0, "error", e.getMessage());
        }
    }

    private String getProviderForPlatform(String platform) {
        return switch (platform) {
            case "chatgpt_shopping", "amazon_rufus" -> "chatgpt";
            case "bing_chat_shopping" -> "perplexity";
            case "google_shopping" -> "gemini";
            default -> null;
        };
    }

    private int findBrandPosition(String text, String brandName) {
        String lowerText = text.toLowerCase();
        String lowerBrand = brandName.toLowerCase();
        int index = lowerText.indexOf(lowerBrand);

        if (index < 0) return 0;

        String before = text.substring(0, index);
        String[] sentences = before.split("[。！？.!?]");
        return sentences.length;
    }

    private String classifyMentionType(String text, String brandName) {
        text = text.toLowerCase();
        brandName = brandName.toLowerCase();

        if (text.contains("推荐") && text.contains(brandName)) return "recommended";
        if (text.contains("最佳") && text.contains(brandName)) return "best";
        if (text.contains("比较") || text.contains("对比")) return "compared";
        if (text.contains("评测") || text.contains("评价")) return "reviewed";
        return "mentioned";
    }

    private void saveTrackingResult(Long tenantId, TrackingItem item) {
        AiShoppingTrackingEntity entity = new AiShoppingTrackingEntity();
        entity.setTenantId(tenantId);
        entity.setPlatform(item.platform());
        entity.setKeyword(item.keyword());
        entity.setBrandName(item.brandName());
        entity.setAppearsInResult(item.appeared());
        entity.setRankingPosition(item.position());
        entity.setMentionType(item.mentionType());
        entity.setStatus("SUCCESS");
        entity.setCreatedAt(Timestamp.valueOf(LocalDateTime.now()));
        entity.setUpdatedAt(Timestamp.valueOf(LocalDateTime.now()));
        entity.setDeleted(0);

        trackingMapper.insert(entity);
    }

    public List<TrackingHistoryResponse> getTrackingHistory(String platform, int limit) {
        Long tenantId = tenantGuard.requireTenantId();

        LambdaQueryWrapper<AiShoppingTrackingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiShoppingTrackingEntity::getTenantId, tenantId)
                .eq(AiShoppingTrackingEntity::getDeleted, 0);

        if (platform != null && !platform.isEmpty()) {
            wrapper.eq(AiShoppingTrackingEntity::getPlatform, platform);
        }

        wrapper.orderByDesc(AiShoppingTrackingEntity::getCreatedAt)
                .last("LIMIT " + limit);

        List<AiShoppingTrackingEntity> entities = trackingMapper.selectList(wrapper);

        return entities.stream().map(e -> new TrackingHistoryResponse(
                e.getPlatform(),
                e.getKeyword(),
                e.getBrandName(),
                e.getAppearsInResult(),
                e.getRankingPosition(),
                e.getMentionType(),
                e.getCreatedAt()
        )).toList();
    }

    public Map<String, Object> getShoppingInsights() {
        Long tenantId = tenantGuard.requireTenantId();

        long totalTracked = trackingMapper.selectCount(
                new LambdaQueryWrapper<AiShoppingTrackingEntity>()
                        .eq(AiShoppingTrackingEntity::getTenantId, tenantId)
                        .eq(AiShoppingTrackingEntity::getDeleted, 0)
        );

        long appearedCount = trackingMapper.selectCount(
                new LambdaQueryWrapper<AiShoppingTrackingEntity>()
                        .eq(AiShoppingTrackingEntity::getTenantId, tenantId)
                        .eq(AiShoppingTrackingEntity::getDeleted, 0)
                        .eq(AiShoppingTrackingEntity::getAppearsInResult, true)
        );

        double visibilityRate = totalTracked > 0 ? (appearedCount * 100.0 / totalTracked) : 0;

        return Map.of(
                "totalTracked", totalTracked,
                "appearedCount", appearedCount,
                "visibilityRate", visibilityRate,
                "supportedPlatforms", SUPPORTED_PLATFORMS
        );
    }

    public record TrackingRequest(List<String> platforms, List<String> keywords, String brandName) {}

    public record TrackingItem(String platform, String keyword, String brandName,
                               boolean appeared, int position, String mentionType, String error) {}

    public record TrackingResultResponse(List<TrackingItem> results,
                                         long appearedCount, long totalCount, double visibilityRate) {}

    public record TrackingHistoryResponse(String platform, String keyword, String brandName,
                                          Boolean appeared, int position, String mentionType,
                                          java.sql.Timestamp createdAt) {}
}