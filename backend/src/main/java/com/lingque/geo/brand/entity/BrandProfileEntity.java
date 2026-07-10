package com.lingque.geo.brand.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("brand_profile")
public class BrandProfileEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public String brandName;

  public String companyName;

  public Long logoFileId;

  public String logoUrl;

  public String website;

  public String industry;

  public String mainProducts;

  public String targetCustomers;

  public String coreAdvantages;

  public String competitors;

  public String brandTone;

  public String forbiddenWords;

  @TableField("brand_voice")
  public String brandVoice;

  public String status;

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
  public String getBrandName() { return brandName; }
  public void setBrandName(String brandName) { this.brandName = brandName; }
  public String getCompanyName() { return companyName; }
  public void setCompanyName(String companyName) { this.companyName = companyName; }
  public Long getLogoFileId() { return logoFileId; }
  public void setLogoFileId(Long logoFileId) { this.logoFileId = logoFileId; }
  public String getLogoUrl() { return logoUrl; }
  public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
  public String getWebsite() { return website; }
  public void setWebsite(String website) { this.website = website; }
  public String getIndustry() { return industry; }
  public void setIndustry(String industry) { this.industry = industry; }
  public String getMainProducts() { return mainProducts; }
  public void setMainProducts(String mainProducts) { this.mainProducts = mainProducts; }
  public String getTargetCustomers() { return targetCustomers; }
  public void setTargetCustomers(String targetCustomers) { this.targetCustomers = targetCustomers; }
  public String getCoreAdvantages() { return coreAdvantages; }
  public void setCoreAdvantages(String coreAdvantages) { this.coreAdvantages = coreAdvantages; }
  public String getCompetitors() { return competitors; }
  public void setCompetitors(String competitors) { this.competitors = competitors; }
  public String getBrandTone() { return brandTone; }
  public void setBrandTone(String brandTone) { this.brandTone = brandTone; }
  public String getForbiddenWords() { return forbiddenWords; }
  public void setForbiddenWords(String forbiddenWords) { this.forbiddenWords = forbiddenWords; }
  public String getBrandVoice() { return brandVoice; }
  public void setBrandVoice(String brandVoice) { this.brandVoice = brandVoice; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
