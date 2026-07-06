package com.lingque.geo.publishing.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("publishing_task")
public class PublishingTaskEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public Long articleId;

  public Long mediaOutletId;

  public String status;

  public String title;

  public String content;

  public BigDecimal price;

  public Long publisherId;

  public String publishUrl;

  public String errorMessage;

  public String supplierOrderId;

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
  public Long getArticleId() { return articleId; }
  public void setArticleId(Long articleId) { this.articleId = articleId; }
  public Long getMediaOutletId() { return mediaOutletId; }
  public void setMediaOutletId(Long mediaOutletId) { this.mediaOutletId = mediaOutletId; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }
  public String getContent() { return content; }
  public void setContent(String content) { this.content = content; }
  public BigDecimal getPrice() { return price; }
  public void setPrice(BigDecimal price) { this.price = price; }
  public Long getPublisherId() { return publisherId; }
  public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }
  public String getPublishUrl() { return publishUrl; }
  public void setPublishUrl(String publishUrl) { this.publishUrl = publishUrl; }
  public String getErrorMessage() { return errorMessage; }
  public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
  public String getSupplierOrderId() { return supplierOrderId; }
  public void setSupplierOrderId(String supplierOrderId) { this.supplierOrderId = supplierOrderId; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
