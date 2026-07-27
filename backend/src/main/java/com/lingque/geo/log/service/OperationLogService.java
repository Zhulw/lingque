package com.lingque.geo.log.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.log.dto.OperationLogResponse;
import com.lingque.geo.log.entity.OperationLogEntity;
import com.lingque.geo.log.mapper.OperationLogMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class OperationLogService extends ServiceImpl<OperationLogMapper, OperationLogEntity> {

  private final TenantGuard tenantGuard;

  public OperationLogService(TenantGuard tenantGuard) {
    this.tenantGuard = tenantGuard;
  }

  public OperationLogResponse getById(String id) {
    Long logId;
    try {
      logId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("操作日志ID格式不正确");
    }

    Long tenantId = tenantGuard.requireTenantId();
    OperationLogEntity entity = getOne(new LambdaQueryWrapper<OperationLogEntity>()
        .eq(OperationLogEntity::getId, logId)
        .eq(OperationLogEntity::getTenantId, tenantId));
    if (entity == null) {
      throw new BizException("操作日志不存在");
    }

    return OperationLogResponse.from(entity);
  }

  public PageResponse<OperationLogResponse> page(
      long pageNo, 
      long pageSize, 
      String module, 
      String operation,
      Long userId
  ) {
    LambdaQueryWrapper<OperationLogEntity> wrapper = new LambdaQueryWrapper<>();

    Long tenantId = tenantGuard.requireTenantId();
    wrapper.eq(OperationLogEntity::getTenantId, tenantId);

    if (StringUtils.hasText(module)) {
      wrapper.eq(OperationLogEntity::getModule, module);
    }

    if (StringUtils.hasText(operation)) {
      wrapper.like(OperationLogEntity::getOperation, operation);
    }

    if (userId != null) {
      wrapper.eq(OperationLogEntity::getUserId, userId);
    }

    wrapper.orderByDesc(OperationLogEntity::getCreatedAt);

    Page<OperationLogEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<OperationLogResponse> records = resultPage.getRecords()
        .stream()
        .map(OperationLogResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public void log(
      Long tenantId,
      Long userId,
      String username,
      String module,
      String operation,
      String description,
      String requestMethod,
      String requestUrl,
      String requestParams,
      Integer responseStatus,
      String ipAddress,
      String userAgent,
      Long executionTime
  ) {
    OperationLogEntity entity = new OperationLogEntity();
    entity.tenantId = tenantId;
    entity.userId = userId;
    entity.username = username;
    entity.module = module;
    entity.operation = operation;
    entity.description = description;
    entity.requestMethod = requestMethod;
    entity.requestUrl = requestUrl;
    entity.requestParams = requestParams;
    entity.responseStatus = responseStatus;
    entity.ipAddress = ipAddress;
    entity.userAgent = userAgent;
    entity.executionTime = executionTime;
    
    save(entity);
  }
}
