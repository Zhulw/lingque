package com.lingque.geo.keyword.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.keyword.dto.*;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class KeywordService extends ServiceImpl<KeywordMapper, KeywordEntity> {

    public KeywordResponse create(KeywordCreateRequest request) {
        Long tenantId = UserContext.getTenantId();

        LambdaQueryWrapper<KeywordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KeywordEntity::getTenantId, tenantId)
                .eq(KeywordEntity::getWord, request.word())
                .eq(KeywordEntity::getDeleted, 0);
        if (count(wrapper) > 0) {
            throw new BizException("关键词已存在");
        }

        KeywordEntity entity = new KeywordEntity();
        entity.tenantId = tenantId;
        entity.word = request.word();
        entity.category = request.category();
        entity.status = StringUtils.hasText(request.status()) ? request.status() : "ACTIVE";
        entity.searchVolume = request.searchVolume() != null ? request.searchVolume() : 0L;
        entity.competition = request.competition();
        entity.trend = request.trend();
        entity.deleted = 0;

        save(entity);
        return KeywordResponse.from(entity);
    }

    public KeywordResponse getById(String id) {
        Long keywordId;
        try {
            keywordId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("关键词ID格式不正确");
        }

        KeywordEntity entity = getById(keywordId);
        if (entity == null || entity.deleted == 1) {
            throw new BizException("关键词不存在");
        }

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
            throw new BizException("无权访问该关键词");
        }

        return KeywordResponse.from(entity);
    }

    public PageResponse<KeywordResponse> page(long pageNo, long pageSize, String category, String status, String keyword) {
        LambdaQueryWrapper<KeywordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KeywordEntity::getDeleted, 0);

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null) {
            wrapper.eq(KeywordEntity::getTenantId, currentTenantId);
        }

        if (StringUtils.hasText(category)) {
            wrapper.eq(KeywordEntity::getCategory, category);
        }

        if (StringUtils.hasText(status)) {
            wrapper.eq(KeywordEntity::getStatus, status);
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.like(KeywordEntity::getWord, keyword.trim());
        }

        wrapper.orderByDesc(KeywordEntity::getCreatedAt);

        Page<KeywordEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

        var records = resultPage.getRecords()
                .stream()
                .map(KeywordResponse::from)
                .toList();

        return PageResponse.of(
                resultPage.getCurrent(),
                resultPage.getSize(),
                resultPage.getTotal(),
                records
        );
    }

    public KeywordResponse update(String id, KeywordUpdateRequest request) {
        Long keywordId;
        try {
            keywordId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("关键词ID格式不正确");
        }

        KeywordEntity entity = getById(keywordId);
        if (entity == null || entity.deleted == 1) {
            throw new BizException("关键词不存在");
        }

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
            throw new BizException("无权修改该关键词");
        }

        if (StringUtils.hasText(request.word())) {
            entity.word = request.word();
        }
        if (StringUtils.hasText(request.category())) {
            entity.category = request.category();
        }
        if (StringUtils.hasText(request.status())) {
            entity.status = request.status();
        }
        if (request.searchVolume() != null) {
            entity.searchVolume = request.searchVolume();
        }
        if (request.competition() != null) {
            entity.competition = request.competition();
        }
        if (request.trend() != null) {
            entity.trend = request.trend();
        }

        updateById(entity);
        return KeywordResponse.from(entity);
    }

    public void delete(String id) {
        Long keywordId;
        try {
            keywordId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("关键词ID格式不正确");
        }

        KeywordEntity entity = getById(keywordId);
        if (entity == null || entity.deleted == 1) {
            throw new BizException("关键词不存在");
        }

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
            throw new BizException("无权删除该关键词");
        }

        entity.deleted = 1;
        updateById(entity);
    }
}
