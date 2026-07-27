package com.lingque.geo.monitoring;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.monitoring.dto.MonitoringRecordResponse;
import com.lingque.geo.monitoring.entity.MonitoringRecordEntity;
import com.lingque.geo.monitoring.mapper.MonitoringRecordMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class MonitoringService extends ServiceImpl<MonitoringRecordMapper, MonitoringRecordEntity> {

  private final TenantGuard tenantGuard;

  public MonitoringService(TenantGuard tenantGuard) {
    this.tenantGuard = tenantGuard;
  }

  public Map<String, Object> summary() {
    Long tenantId = tenantGuard.requireTenantId();

    LambdaQueryWrapper<MonitoringRecordEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(MonitoringRecordEntity::getTenantId, tenantId);
    wrapper.orderByDesc(MonitoringRecordEntity::getRecordedAt);
    wrapper.last("LIMIT 1");

    MonitoringRecordEntity latest = getOne(wrapper);

    if (latest != null) {
      BigDecimal mentionRate = latest.mentionRate != null ? latest.mentionRate : BigDecimal.ZERO;
      BigDecimal recommendRate = latest.recommendRate != null ? latest.recommendRate : BigDecimal.ZERO;

      return Map.of(
          "sampledAt", Instant.now().toString(),
          "mentionRate", mentionRate,
          "recommendRate", recommendRate,
          "platforms", List.of("豆包", "DeepSeek", "Kimi", "通义千问", "腾讯混元", "文心一言"),
          "hasData", true
      );
    }

    // 没有监测数据时返回默认值0，而不是假数据
    return Map.of(
        "sampledAt", Instant.now().toString(),
        "mentionRate", BigDecimal.ZERO,
        "recommendRate", BigDecimal.ZERO,
        "platforms", List.of("豆包", "DeepSeek", "Kimi", "通义千问", "腾讯混元", "文心一言"),
        "hasData", false,
        "message", "暂无监测数据，请先创建监测记录"
    );
  }

  public MonitoringRecordResponse getById(String id) {
    Long recordId;
    try {
      recordId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("记录ID格式不正确");
    }

    Long tenantId = tenantGuard.requireTenantId();
    MonitoringRecordEntity entity = getOne(new LambdaQueryWrapper<MonitoringRecordEntity>()
        .eq(MonitoringRecordEntity::getId, recordId)
        .eq(MonitoringRecordEntity::getTenantId, tenantId));
    if (entity == null) {
      throw new BizException("记录不存在");
    }

    return MonitoringRecordResponse.from(entity);
  }

  public PageResponse<MonitoringRecordResponse> page(long pageNo, long pageSize, String platform) {
    LambdaQueryWrapper<MonitoringRecordEntity> wrapper = new LambdaQueryWrapper<>();

    Long tenantId = tenantGuard.requireTenantId();
    wrapper.eq(MonitoringRecordEntity::getTenantId, tenantId);

    if (platform != null && !platform.isEmpty()) {
      wrapper.eq(MonitoringRecordEntity::getPlatform, platform);
    }

    wrapper.orderByDesc(MonitoringRecordEntity::getRecordedAt);

    Page<MonitoringRecordEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<MonitoringRecordResponse> records = resultPage.getRecords()
        .stream()
        .map(MonitoringRecordResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public MonitoringRecordResponse create(MonitoringRecordEntity request) {
    Long tenantId = tenantGuard.requireTenantId();

    MonitoringRecordEntity entity = new MonitoringRecordEntity();
    entity.tenantId = tenantId;
    entity.platform = request.platform;
    entity.mentionRate = request.mentionRate;
    entity.recommendRate = request.recommendRate;
    entity.totalMentions = request.totalMentions;
    entity.positiveMentions = request.positiveMentions;
    entity.negativeMentions = request.negativeMentions;
    entity.neutralMentions = request.neutralMentions;
    entity.recordedAt = request.recordedAt != null ? request.recordedAt : OffsetDateTime.now();

    save(entity);
    return MonitoringRecordResponse.from(entity);
  }
}
