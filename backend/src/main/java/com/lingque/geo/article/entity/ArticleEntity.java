package com.lingque.geo.article.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("article")
public class ArticleEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public String title;

  public String content;

  public String summary;

  public String coverImage;

  public Long authorId;

  public String status;

  public String tags;

  public String keywords;

  public String schemaJsonLd;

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
  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }
  public String getContent() { return content; }
  public void setContent(String content) { this.content = content; }
  public String getSummary() { return summary; }
  public void setSummary(String summary) { this.summary = summary; }
  public String getCoverImage() { return coverImage; }
  public void setCoverImage(String coverImage) { this.coverImage = coverImage; }
  public Long getAuthorId() { return authorId; }
  public void setAuthorId(Long authorId) { this.authorId = authorId; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public String getTags() { return tags; }
  public void setTags(String tags) { this.tags = tags; }
  public String getKeywords() { return keywords; }
  public void setKeywords(String keywords) { this.keywords = keywords; }
  public String getSchemaJsonLd() { return schemaJsonLd; }
  public void setSchemaJsonLd(String schemaJsonLd) { this.schemaJsonLd = schemaJsonLd; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
