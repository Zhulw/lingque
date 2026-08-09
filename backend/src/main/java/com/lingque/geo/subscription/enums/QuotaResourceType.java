package com.lingque.geo.subscription.enums;

/**
 * 租户额度资源类型。
 *
 * <p>所有 AI 功能、存储、API 调用的配额类型统一在此定义，避免业务层硬编码字符串。
 * 数据库存储仍使用字符串，便于查询和扩展。</p>
 */
public enum QuotaResourceType {

    AI_VISIBILITY_CHECK("AI_VISIBILITY_CHECK", "AI可见度检测"),
    ARTICLE_GENERATE("ARTICLE_GENERATE", "文章生成"),
    AI_IMAGE_GENERATE("AI_IMAGE_GENERATE", "AI图片生成"),
    CRAWLER_TASK("CRAWLER_TASK", "爬虫抓取"),
    EEAT_ASSESSMENT("EEAT_ASSESSMENT", "E-E-A-T评分"),
    CONTENT_OPTIMIZER("CONTENT_OPTIMIZER", "内容优化建议"),
    BRAND_KNOWLEDGE_ASSET("BRAND_KNOWLEDGE_ASSET", "品牌知识库"),
    MEDIA_STORAGE("MEDIA_STORAGE", "媒体资源库"),
    API_REQUEST("API_REQUEST", "API调用");

    private final String code;
    private final String displayName;

    QuotaResourceType(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static QuotaResourceType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (QuotaResourceType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 是否受订阅有效期约束。存储类资源通常不受订阅过期影响。
     */
    public boolean isSubscriptionBounded() {
        return this != MEDIA_STORAGE;
    }
}
