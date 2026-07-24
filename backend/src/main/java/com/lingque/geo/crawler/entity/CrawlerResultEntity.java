package com.lingque.geo.crawler.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.OffsetDateTime;

@TableName("crawler_result")
public class CrawlerResultEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;

  public Long taskId;

  public String provider;

  public String model;

  public String question;

  public String answer;

  public Boolean brandMentioned;

  public Integer mentionCount;

  public Integer rankPosition;

  public Integer answerLength;

  public Long durationMs;

  public String status;

  public String errorMessage;

  @TableLogic
  public Integer deleted;

  @TableField(fill = FieldFill.INSERT)
  public OffsetDateTime createdAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
  public Long getTaskId() { return taskId; }
  public void setTaskId(Long taskId) { this.taskId = taskId; }
  public String getProvider() { return provider; }
  public void setProvider(String provider) { this.provider = provider; }
  public String getModel() { return model; }
  public void setModel(String model) { this.model = model; }
  public String getQuestion() { return question; }
  public void setQuestion(String question) { this.question = question; }
  public String getAnswer() { return answer; }
  public void setAnswer(String answer) { this.answer = answer; }
  public Boolean getBrandMentioned() { return brandMentioned; }
  public void setBrandMentioned(Boolean brandMentioned) { this.brandMentioned = brandMentioned; }
  public Integer getMentionCount() { return mentionCount; }
  public void setMentionCount(Integer mentionCount) { this.mentionCount = mentionCount; }
  public Integer getRankPosition() { return rankPosition; }
  public void setRankPosition(Integer rankPosition) { this.rankPosition = rankPosition; }
  public Integer getAnswerLength() { return answerLength; }
  public void setAnswerLength(Integer answerLength) { this.answerLength = answerLength; }
  public Long getDurationMs() { return durationMs; }
  public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public String getErrorMessage() { return errorMessage; }
  public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

  public String sentimentType;
  public Boolean isCoreRecommendation;
  public String sourceUrls;

  public String getSentimentType() { return sentimentType; }
  public void setSentimentType(String sentimentType) { this.sentimentType = sentimentType; }

  public Boolean getIsCoreRecommendation() { return isCoreRecommendation; }
  public void setIsCoreRecommendation(Boolean isCoreRecommendation) { this.isCoreRecommendation = isCoreRecommendation; }

  public String getSourceUrls() { return sourceUrls; }
  public void setSourceUrls(String sourceUrls) { this.sourceUrls = sourceUrls; }
}
