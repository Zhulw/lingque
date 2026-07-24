package com.lingque.geo.shopping.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.sql.Timestamp;

@TableName("ai_shopping_tracking")
public class AiShoppingTrackingEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long tenantId;
    private String platform;
    private String keyword;
    private String brandName;
    private Boolean appearsInResult;
    private Integer rankingPosition;
    private String mentionType;
    private String competitorInfo;
    private String rawResponse;
    private String status;
    private String errorMessage;

    @TableField(fill = com.baomidou.mybatisplus.annotation.FieldFill.INSERT)
    private Timestamp createdAt;

    @TableField(fill = com.baomidou.mybatisplus.annotation.FieldFill.UPDATE)
    private Timestamp updatedAt;

    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getBrandName() { return brandName; }
    public void setBrandName(String brandName) { this.brandName = brandName; }
    public Boolean getAppearsInResult() { return appearsInResult; }
    public void setAppearsInResult(Boolean appearsInResult) { this.appearsInResult = appearsInResult; }
    public Integer getRankingPosition() { return rankingPosition; }
    public void setRankingPosition(Integer rankingPosition) { this.rankingPosition = rankingPosition; }
    public String getMentionType() { return mentionType; }
    public void setMentionType(String mentionType) { this.mentionType = mentionType; }
    public String getCompetitorInfo() { return competitorInfo; }
    public void setCompetitorInfo(String competitorInfo) { this.competitorInfo = competitorInfo; }
    public String getRawResponse() { return rawResponse; }
    public void setRawResponse(String rawResponse) { this.rawResponse = rawResponse; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}