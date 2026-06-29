package com.lingque.geo.article.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.article.dto.*;
import com.lingque.geo.article.entity.ArticleEntity;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ArticleService extends ServiceImpl<ArticleMapper, ArticleEntity> {

  public ArticleResponse create(ArticleCreateRequest request) {
    Long tenantId = UserContext.getTenantId();
    Long userId = UserContext.getUserId();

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
    Long articleId;
    try {
      articleId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("文章ID格式不正确");
    }

    ArticleEntity entity = getById(articleId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("文章不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权访问该文章");
    }

    return ArticleResponse.from(entity);
  }

  public PageResponse<ArticleResponse> page(long pageNo, long pageSize, String status, String keyword) {
    LambdaQueryWrapper<ArticleEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(ArticleEntity::getDeleted, 0);

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null) {
      wrapper.eq(ArticleEntity::getTenantId, currentTenantId);
    }

    if (StringUtils.hasText(status)) {
      wrapper.eq(ArticleEntity::getStatus, status);
    }

    if (StringUtils.hasText(keyword)) {
      wrapper.and(w -> w
          .like(ArticleEntity::getTitle, keyword.trim())
          .or()
          .like(ArticleEntity::getContent, keyword.trim())
      );
    }

    wrapper.orderByDesc(ArticleEntity::getCreatedAt);

    Page<ArticleEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<ArticleResponse> records = resultPage.getRecords()
        .stream()
        .map(ArticleResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public ArticleResponse update(String id, ArticleUpdateRequest request) {
    Long articleId;
    try {
      articleId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("文章ID格式不正确");
    }

    ArticleEntity entity = getById(articleId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("文章不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权修改该文章");
    }

    if (StringUtils.hasText(request.title())) {
      entity.title = request.title();
    }
    if (StringUtils.hasText(request.content())) {
      entity.content = request.content();
    }
    if (StringUtils.hasText(request.summary())) {
      entity.summary = request.summary();
    }
    if (StringUtils.hasText(request.coverImage())) {
      entity.coverImage = request.coverImage();
    }
    if (StringUtils.hasText(request.status())) {
      entity.status = request.status();
    }
    if (request.tags() != null) {
      entity.tags = String.join(",", request.tags());
    }
    if (request.keywords() != null) {
      entity.keywords = String.join(",", request.keywords());
    }

    updateById(entity);
    return ArticleResponse.from(entity);
  }

  public void delete(String id) {
    Long articleId;
    try {
      articleId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("文章ID格式不正确");
    }

    ArticleEntity entity = getById(articleId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("文章不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权删除该文章");
    }

    entity.deleted = 1;
    updateById(entity);
  }
}
