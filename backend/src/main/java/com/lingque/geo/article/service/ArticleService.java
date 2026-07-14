package com.lingque.geo.article.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.article.dto.*;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ArticleService extends ServiceImpl<ArticleMapper, ArticleEntity> {

  private final TenantGuard tenantGuard;

  public ArticleService(TenantGuard tenantGuard) {
    this.tenantGuard = tenantGuard;
  }

  public ArticleResponse create(ArticleCreateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    Long userId = tenantGuard.requireUserId();

    ArticleEntity entity = new ArticleEntity();
    entity.tenantId = tenantId;
    entity.title = request.title();
    entity.content = request.content();
    entity.summary = request.summary();
    entity.coverImage = request.coverImage();
    entity.authorId = request.authorId() != null ? request.authorId() : userId;
    entity.status = StringUtils.hasText(request.status()) ? request.status() : "DRAFT";
    entity.tags = request.tags() != null ? String.join(",", request.tags()) : null;
    entity.keywords = request.keywords() != null ? String.join(",", request.keywords()) : null;
    entity.deleted = 0;

    save(entity);
    return ArticleResponse.from(entity);
  }

  public ArticleResponse getById(String id) {
    return ArticleResponse.from(loadForCurrentTenant(id));
  }

  public PageResponse<ArticleResponse> page(long pageNo, long pageSize, String status, String keyword) {
    Long tenantId = tenantGuard.requireTenantId();

    LambdaQueryWrapper<ArticleEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(ArticleEntity::getTenantId, tenantId);
    wrapper.eq(ArticleEntity::getDeleted, 0);

    if (StringUtils.hasText(status)) {
      wrapper.eq(ArticleEntity::getStatus, status);
    }

    if (StringUtils.hasText(keyword)) {
      String q = keyword.trim();
      wrapper.and(w -> w
          .like(ArticleEntity::getTitle, q)
          .or()
          .like(ArticleEntity::getContent, q)
      );
    }

    wrapper.orderByDesc(ArticleEntity::getCreatedAt);

    Page<ArticleEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<ArticleResponse> records = resultPage.getRecords()
        .stream()
        .map(ArticleResponse::from)
        .toList();

    return PageResponse.of(resultPage.getCurrent(), resultPage.getSize(), resultPage.getTotal(), records);
  }

  public ArticleResponse update(String id, ArticleUpdateRequest request) {
    ArticleEntity entity = loadForCurrentTenant(id);

    if (StringUtils.hasText(request.title())) entity.title = request.title();
    if (StringUtils.hasText(request.content())) entity.content = request.content();
    if (StringUtils.hasText(request.summary())) entity.summary = request.summary();
    if (StringUtils.hasText(request.coverImage())) entity.coverImage = request.coverImage();
    if (StringUtils.hasText(request.status())) entity.status = request.status();
    if (request.tags() != null) entity.tags = String.join(",", request.tags());
    if (request.keywords() != null) entity.keywords = String.join(",", request.keywords());
    if (request.schemaJsonLd() != null) entity.schemaJsonLd = request.schemaJsonLd();

    updateById(entity);
    return ArticleResponse.from(entity);
  }

  public void delete(String id) {
    ArticleEntity entity = loadForCurrentTenant(id);
    entity.deleted = 1;
    updateById(entity);
  }

  private ArticleEntity loadForCurrentTenant(String id) {
    Long articleId = parseId(id);
    Long tenantId = tenantGuard.requireTenantId();

    ArticleEntity entity = getOne(new LambdaQueryWrapper<ArticleEntity>()
        .eq(ArticleEntity::getId, articleId)
        .eq(ArticleEntity::getTenantId, tenantId)
        .eq(ArticleEntity::getDeleted, 0));

    if (entity == null) {
      throw new BizException("文章不存在");
    }

    return entity;
  }

  private Long parseId(String id) {
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("文章ID格式不正确");
    }
  }
}
