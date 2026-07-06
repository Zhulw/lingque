package com.lingque.geo.media.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("media_outlet")
public class MediaOutletEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public String code;

  public String name;

  public String category;

  public String region;

  public String tags;

  public String platforms;

  public BigDecimal price;

  public String deliveryTime;

  public String notes;

  public Boolean isAvailable;

  public Boolean supportsUrl;

  public Boolean supportsContact;

  public Boolean supportsImage;

  public Boolean isSelfMedia;

  public String supplierCode;

  public String description;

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
  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }
  public String getCategory() { return category; }
  public void setCategory(String category) { this.category = category; }
  public String getRegion() { return region; }
  public void setRegion(String region) { this.region = region; }
  public String getTags() { return tags; }
  public void setTags(String tags) { this.tags = tags; }
  public String getPlatforms() { return platforms; }
  public void setPlatforms(String platforms) { this.platforms = platforms; }
  public BigDecimal getPrice() { return price; }
  public void setPrice(BigDecimal price) { this.price = price; }
  public String getDeliveryTime() { return deliveryTime; }
  public void setDeliveryTime(String deliveryTime) { this.deliveryTime = deliveryTime; }
  public String getNotes() { return notes; }
  public void setNotes(String notes) { this.notes = notes; }
  public Boolean getIsAvailable() { return isAvailable; }
  public void setIsAvailable(Boolean isAvailable) { this.isAvailable = isAvailable; }
  public Boolean getSupportsUrl() { return supportsUrl; }
  public void setSupportsUrl(Boolean supportsUrl) { this.supportsUrl = supportsUrl; }
  public Boolean getSupportsContact() { return supportsContact; }
  public void setSupportsContact(Boolean supportsContact) { this.supportsContact = supportsContact; }
  public Boolean getSupportsImage() { return supportsImage; }
  public void setSupportsImage(Boolean supportsImage) { this.supportsImage = supportsImage; }
  public Boolean getIsSelfMedia() { return isSelfMedia; }
  public void setIsSelfMedia(Boolean isSelfMedia) { this.isSelfMedia = isSelfMedia; }
  public String getSupplierCode() { return supplierCode; }
  public void setSupplierCode(String supplierCode) { this.supplierCode = supplierCode; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
