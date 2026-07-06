package com.lingque.geo.site.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.site.dto.SiteConfigCreateRequest;
import com.lingque.geo.site.dto.SiteConfigResponse;
import com.lingque.geo.site.dto.SiteConfigUpdateRequest;
import com.lingque.geo.site.entity.SiteConfigEntity;
import com.lingque.geo.site.mapper.SiteConfigMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SiteConfigService extends ServiceImpl<SiteConfigMapper, SiteConfigEntity> {

  public SiteConfigResponse create(SiteConfigCreateRequest request) {
    Long tenantId = UserContext.getTenantId();

    SiteConfigEntity entity = new SiteConfigEntity();
    entity.tenantId = tenantId;
    entity.domain = request.domain();
    entity.siteName = request.siteName();
    entity.siteDescription = request.siteDescription();
    entity.logoUrl = request.logoUrl();
    entity.faviconUrl = request.faviconUrl();
    entity.seoKeywords = request.seoKeywords();
    entity.seoDescription = request.seoDescription();
    entity.socialLinks = request.socialLinks();
    entity.contactInfo = request.contactInfo();
    entity.customCss = request.customCss();
    entity.customJs = request.customJs();
    entity.isActive = request.isActive() != null ? request.isActive() : true;
    entity.deleted = 0;

    save(entity);
    return SiteConfigResponse.from(entity);
  }

  public SiteConfigResponse getById(String id) {
    Long configId;
    try {
      configId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("站点配置ID格式不正确");
    }

    SiteConfigEntity entity = getById(configId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("站点配置不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权访问该站点配置");
    }

    return SiteConfigResponse.from(entity);
  }

  public SiteConfigResponse getCurrent() {
    Long tenantId = UserContext.getTenantId();
    LambdaQueryWrapper<SiteConfigEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SiteConfigEntity::getTenantId, tenantId);
    wrapper.eq(SiteConfigEntity::getDeleted, 0);
    wrapper.orderByDesc(SiteConfigEntity::getCreatedAt);
    wrapper.last("LIMIT 1");

    SiteConfigEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("站点配置不存在");
    }

    return SiteConfigResponse.from(entity);
  }

  public PageResponse<SiteConfigResponse> page(long pageNo, long pageSize, Boolean isActive) {
    LambdaQueryWrapper<SiteConfigEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SiteConfigEntity::getDeleted, 0);

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null) {
      wrapper.eq(SiteConfigEntity::getTenantId, currentTenantId);
    }

    if (isActive != null) {
      wrapper.eq(SiteConfigEntity::getIsActive, isActive);
    }

    wrapper.orderByDesc(SiteConfigEntity::getCreatedAt);

    Page<SiteConfigEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<SiteConfigResponse> records = resultPage.getRecords()
        .stream()
        .map(SiteConfigResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public SiteConfigResponse update(String id, SiteConfigUpdateRequest request) {
    Long configId;
    try {
      configId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("站点配置ID格式不正确");
    }

    SiteConfigEntity entity = getById(configId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("站点配置不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权修改该站点配置");
    }

    if (StringUtils.hasText(request.domain())) {
      entity.domain = request.domain();
    }
    if (StringUtils.hasText(request.siteName())) {
      entity.siteName = request.siteName();
    }
    if (StringUtils.hasText(request.siteDescription())) {
      entity.siteDescription = request.siteDescription();
    }
    if (StringUtils.hasText(request.logoUrl())) {
      entity.logoUrl = request.logoUrl();
    }
    if (StringUtils.hasText(request.faviconUrl())) {
      entity.faviconUrl = request.faviconUrl();
    }
    if (StringUtils.hasText(request.seoKeywords())) {
      entity.seoKeywords = request.seoKeywords();
    }
    if (StringUtils.hasText(request.seoDescription())) {
      entity.seoDescription = request.seoDescription();
    }
    if (StringUtils.hasText(request.socialLinks())) {
      entity.socialLinks = request.socialLinks();
    }
    if (StringUtils.hasText(request.contactInfo())) {
      entity.contactInfo = request.contactInfo();
    }
    if (StringUtils.hasText(request.customCss())) {
      entity.customCss = request.customCss();
    }
    if (StringUtils.hasText(request.customJs())) {
      entity.customJs = request.customJs();
    }
    if (request.isActive() != null) {
      entity.isActive = request.isActive();
    }

    updateById(entity);
    return SiteConfigResponse.from(entity);
  }

  public void delete(String id) {
    Long configId;
    try {
      configId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("站点配置ID格式不正确");
    }

    SiteConfigEntity entity = getById(configId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("站点配置不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权删除该站点配置");
    }

    entity.deleted = 1;
    updateById(entity);
  }
}
