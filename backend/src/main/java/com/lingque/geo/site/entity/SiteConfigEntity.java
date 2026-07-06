package com.lingque.geo.site.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("site_config")
public class SiteConfigEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public String domain;

  public String siteName;

  public String siteDescription;

  public String logoUrl;

  public String faviconUrl;

  public String seoKeywords;

  public String seoDescription;

  public String socialLinks;

  public String contactInfo;

  public String customCss;

  public String customJs;

  public Boolean isActive;

  @TableLogic
  public Integer deleted;

  @TableField(fill = FieldFill.INSERT)
  public OffsetDateTime createdAt;

  @TableField(fill = FieldFill.INSERT_UPDATE)
  public OffsetDateTime updatedAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
  public String getDomain() { return domain; }
  public void setDomain(String domain) { this.domain = domain; }
  public String getSiteName() { return siteName; }
  public void setSiteName(String siteName) { this.siteName = siteName; }
  public String getSiteDescription() { return siteDescription; }
  public void setSiteDescription(String siteDescription) { this.siteDescription = siteDescription; }
  public String getLogoUrl() { return logoUrl; }
  public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
  public String getFaviconUrl() { return faviconUrl; }
  public void setFaviconUrl(String faviconUrl) { this.faviconUrl = faviconUrl; }
  public String getSeoKeywords() { return seoKeywords; }
  public void setSeoKeywords(String seoKeywords) { this.seoKeywords = seoKeywords; }
  public String getSeoDescription() { return seoDescription; }
  public void setSeoDescription(String seoDescription) { this.seoDescription = seoDescription; }
  public String getSocialLinks() { return socialLinks; }
  public void setSocialLinks(String socialLinks) { this.socialLinks = socialLinks; }
  public String getContactInfo() { return contactInfo; }
  public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }
  public String getCustomCss() { return customCss; }
  public void setCustomCss(String customCss) { this.customCss = customCss; }
  public String getCustomJs() { return customJs; }
  public void setCustomJs(String customJs) { this.customJs = customJs; }
  public Boolean getIsActive() { return isActive; }
  public void setIsActive(Boolean isActive) { this.isActive = isActive; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
