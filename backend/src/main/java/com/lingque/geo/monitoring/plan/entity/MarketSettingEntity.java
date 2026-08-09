package com.lingque.geo.monitoring.plan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.OffsetDateTime;

/** 市场设置：租户级市场/语言/目标客户上下文，用于注入可见度监测 */
@TableName("market_setting")
public class MarketSettingEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private String countriesJson;

    private String languagesJson;

    private String priorityCountriesJson;

    private String targetUsers;

    private String industry;

    private String goals;

    @TableLogic
    private Integer deleted;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getCountriesJson() { return countriesJson; }
    public void setCountriesJson(String countriesJson) { this.countriesJson = countriesJson; }
    public String getLanguagesJson() { return languagesJson; }
    public void setLanguagesJson(String languagesJson) { this.languagesJson = languagesJson; }
    public String getPriorityCountriesJson() { return priorityCountriesJson; }
    public void setPriorityCountriesJson(String priorityCountriesJson) { this.priorityCountriesJson = priorityCountriesJson; }
    public String getTargetUsers() { return targetUsers; }
    public void setTargetUsers(String targetUsers) { this.targetUsers = targetUsers; }
    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }
    public String getGoals() { return goals; }
    public void setGoals(String goals) { this.goals = goals; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
