package com.lingque.geo.referral.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.OffsetDateTime;

/** AI Referral 会话：按客户端会话聚合页面浏览与转化状态 */
@TableName("ai_referral_session")
public class AiReferralSessionEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private String sessionId;

    private Long articleId;

    private String platformCode;

    private Boolean isAi;

    private String refererDomain;

    private String entryPath;

    private String utmSource;

    private String utmMedium;

    private String utmCampaign;

    private String utmContent;

    private Integer pageviews;

    private Boolean converted;

    private OffsetDateTime firstSeenAt;

    private OffsetDateTime lastSeenAt;

    private OffsetDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public Long getArticleId() { return articleId; }
    public void setArticleId(Long articleId) { this.articleId = articleId; }
    public String getPlatformCode() { return platformCode; }
    public void setPlatformCode(String platformCode) { this.platformCode = platformCode; }
    public Boolean getIsAi() { return isAi; }
    public void setIsAi(Boolean isAi) { this.isAi = isAi; }
    public String getRefererDomain() { return refererDomain; }
    public void setRefererDomain(String refererDomain) { this.refererDomain = refererDomain; }
    public String getEntryPath() { return entryPath; }
    public void setEntryPath(String entryPath) { this.entryPath = entryPath; }
    public String getUtmSource() { return utmSource; }
    public void setUtmSource(String utmSource) { this.utmSource = utmSource; }
    public String getUtmMedium() { return utmMedium; }
    public void setUtmMedium(String utmMedium) { this.utmMedium = utmMedium; }
    public String getUtmCampaign() { return utmCampaign; }
    public void setUtmCampaign(String utmCampaign) { this.utmCampaign = utmCampaign; }
    public String getUtmContent() { return utmContent; }
    public void setUtmContent(String utmContent) { this.utmContent = utmContent; }
    public Integer getPageviews() { return pageviews; }
    public void setPageviews(Integer pageviews) { this.pageviews = pageviews; }
    public Boolean getConverted() { return converted; }
    public void setConverted(Boolean converted) { this.converted = converted; }
    public OffsetDateTime getFirstSeenAt() { return firstSeenAt; }
    public void setFirstSeenAt(OffsetDateTime firstSeenAt) { this.firstSeenAt = firstSeenAt; }
    public OffsetDateTime getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(OffsetDateTime lastSeenAt) { this.lastSeenAt = lastSeenAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
