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
  public Integer deleted;
  public OffsetDateTime createdAt;
  public OffsetDateTime updatedAt;
}
