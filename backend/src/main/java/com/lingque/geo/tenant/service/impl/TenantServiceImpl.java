package com.lingque.geo.tenant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.tenant.dto.TenantCreateRequest;
import com.lingque.geo.tenant.dto.TenantResponse;
import com.lingque.geo.tenant.dto.TenantUpdateRequest;
import com.lingque.geo.tenant.entity.TenantEntity;
import com.lingque.geo.tenant.mapper.TenantMapper;
import com.lingque.geo.tenant.service.TenantService;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class TenantServiceImpl extends ServiceImpl<TenantMapper, TenantEntity> implements TenantService {

  @Override
  public TenantResponse create(TenantCreateRequest request) {
    TenantEntity entity = new TenantEntity();
    entity.name = request.name();
    entity.shortName = request.shortName();
    entity.industry = request.industry();
    entity.contactName = request.contactName();
    entity.contactPhone = request.contactPhone();
    entity.contactEmail = request.contactEmail();
    entity.remark = request.remark();
    entity.logoUrl = request.logoUrl();
    entity.website = request.website();
    entity.scale = request.scale();
    entity.description = request.description();
    entity.region = request.region();
    entity.timezone = StringUtils.hasText(request.timezone()) ? request.timezone() : "Asia/Shanghai";
    entity.brandColor = StringUtils.hasText(request.brandColor()) ? request.brandColor() : "#2563eb";
    entity.status = "ACTIVE";
    entity.deleted = 0;
    entity.createdAt = OffsetDateTime.now();
    entity.updatedAt = OffsetDateTime.now();

    save(entity);
    return TenantResponse.from(entity);
  }

  @Override
  public TenantResponse getById(String id) {
    return TenantResponse.from(getTenant(id));
  }

  @Override
  public PageResponse<TenantResponse> page(long pageNo, long pageSize, String keyword) {
    QueryWrapper<TenantEntity> wrapper = new QueryWrapper<>();
    wrapper.eq("deleted", 0);

    if (StringUtils.hasText(keyword)) {
      wrapper.and(w -> w
          .like("name", keyword)
          .or()
          .like("short_name", keyword)
          .or()
          .like("industry", keyword)
      );
    }

    wrapper.orderByDesc("created_at");

    Page<TenantEntity> resultPage = super.page(new Page<>(pageNo, pageSize), wrapper);

    List<TenantResponse> records = resultPage.getRecords()
        .stream()
        .map(TenantResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  @Override
  public TenantResponse update(String id, TenantUpdateRequest request) {
    TenantEntity entity = getTenant(id);

    entity.name = request.name();
    entity.shortName = request.shortName();
    entity.industry = request.industry();
    entity.contactName = request.contactName();
    entity.contactPhone = request.contactPhone();
    entity.contactEmail = request.contactEmail();
    entity.remark = request.remark();
    entity.logoUrl = request.logoUrl();
    entity.website = request.website();
    entity.scale = request.scale();
    entity.description = request.description();
    entity.region = request.region();
    if (StringUtils.hasText(request.timezone())) {
      entity.timezone = request.timezone();
    }
    if (StringUtils.hasText(request.brandColor())) {
      entity.brandColor = request.brandColor();
    }

    if (StringUtils.hasText(request.status())) {
      entity.status = request.status();
    }

    entity.updatedAt = OffsetDateTime.now();

    updateById(entity);
    return TenantResponse.from(entity);
  }

  @Override
  public void delete(String id) {
    TenantEntity entity = getTenant(id);
    entity.deleted = 1;
    entity.updatedAt = OffsetDateTime.now();
    updateById(entity);
  }

  private TenantEntity getTenant(String id) {
    Long tenantId;
    try {
      tenantId = Long.valueOf(id);
    } catch (NumberFormatException ex) {
      throw new BizException("企业ID格式不正确");
    }

    TenantEntity entity = getById(tenantId);
    if (entity == null || Integer.valueOf(1).equals(entity.deleted)) {
      throw new BizException("企业不存在");
    }

    return entity;
  }
}
