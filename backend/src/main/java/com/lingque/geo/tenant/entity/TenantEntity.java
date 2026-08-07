package com.lingque.geo.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.OffsetDateTime;

@TableName("tenant")
public class TenantEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public String name;
  public String shortName;
  public String industry;
  public String contactName;
  public String contactPhone;
  public String contactEmail;
  public String status;
  public String remark;
  public String logoUrl;
  public String website;
  public String scale;
  public String description;
  public String region;
  public String timezone;
  public String brandColor;
  public Integer deleted;
  public OffsetDateTime createdAt;
  public OffsetDateTime updatedAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }
  public String getShortName() { return shortName; }
  public void setShortName(String shortName) { this.shortName = shortName; }
  public String getIndustry() { return industry; }
  public void setIndustry(String industry) { this.industry = industry; }
  public String getContactName() { return contactName; }
  public void setContactName(String contactName) { this.contactName = contactName; }
  public String getContactPhone() { return contactPhone; }
  public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
  public String getContactEmail() { return contactEmail; }
  public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public String getRemark() { return remark; }
  public void setRemark(String remark) { this.remark = remark; }
  public String getLogoUrl() { return logoUrl; }
  public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
  public String getWebsite() { return website; }
  public void setWebsite(String website) { this.website = website; }
  public String getScale() { return scale; }
  public void setScale(String scale) { this.scale = scale; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
  public String getRegion() { return region; }
  public void setRegion(String region) { this.region = region; }
  public String getTimezone() { return timezone; }
  public void setTimezone(String timezone) { this.timezone = timezone; }
  public String getBrandColor() { return brandColor; }
  public void setBrandColor(String brandColor) { this.brandColor = brandColor; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
