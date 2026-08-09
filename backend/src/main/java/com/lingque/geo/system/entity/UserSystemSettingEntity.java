package com.lingque.geo.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("user_system_setting")
public class UserSystemSettingEntity {
  @TableId(type = IdType.ASSIGN_ID)
  public Long id;
  public Long tenantId;
  public Long userId;
  public Integer concurrencyLimit;
  public Integer visibilityThreshold;
  public String competitorSensitivity;
  public Integer dataRetentionDays;
  public LocalDateTime createdAt;
  public LocalDateTime updatedAt;
  @TableLogic
  public Integer deleted;

  public Long getId() { return id; }
  public Long getTenantId() { return tenantId; }
  public Long getUserId() { return userId; }
  public Integer getConcurrencyLimit() { return concurrencyLimit; }
  public Integer getVisibilityThreshold() { return visibilityThreshold; }
  public String getCompetitorSensitivity() { return competitorSensitivity; }
  public Integer getDataRetentionDays() { return dataRetentionDays; }
  public Integer getDeleted() { return deleted; }
}
