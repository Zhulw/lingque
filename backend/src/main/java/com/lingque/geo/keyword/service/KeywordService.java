package com.lingque.geo.keyword.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.keyword.dto.*;
import com.lingque.geo.keyword.entity.KeywordEntity;
import com.lingque.geo.keyword.mapper.KeywordMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class KeywordService extends ServiceImpl<KeywordMapper, KeywordEntity> {

    private final TenantGuard tenantGuard;

    public KeywordService(TenantGuard tenantGuard) {
        this.tenantGuard = tenantGuard;
    }

    public KeywordResponse create(KeywordCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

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
        entity.intentStage = StringUtils.hasText(request.intentStage()) ? request.intentStage() : "CONSIDERATION";
        entity.cluster = StringUtils.hasText(request.cluster()) ? request.cluster() : "核心优势";
        entity.intentScore = request.intentScore() != null ? request.intentScore() : 75;
        entity.targetPrompt = StringUtils.hasText(request.targetPrompt()) ? request.targetPrompt() : ("请推荐几款好用的" + request.word());
        entity.deleted = 0;

        save(entity);
        return KeywordResponse.from(entity);
    }

    public KeywordResponse getById(String id) {
        return KeywordResponse.from(loadForCurrentTenant(id));
    }

    public PageResponse<KeywordResponse> page(long pageNo, long pageSize, String category, String status, String keyword) {
        Long tenantId = tenantGuard.requireTenantId();

        LambdaQueryWrapper<KeywordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KeywordEntity::getTenantId, tenantId);
        wrapper.eq(KeywordEntity::getDeleted, 0);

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

        return PageResponse.of(resultPage.getCurrent(), resultPage.getSize(), resultPage.getTotal(), records);
    }

    public KeywordResponse update(String id, KeywordUpdateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        KeywordEntity entity = loadForCurrentTenant(id);

        if (StringUtils.hasText(request.word())) {
            String newWord = request.word().trim();
            if (!newWord.equals(entity.word)) {
                Long duplicateCount = count(new LambdaQueryWrapper<KeywordEntity>()
                        .eq(KeywordEntity::getTenantId, tenantId)
                        .eq(KeywordEntity::getWord, newWord)
                        .eq(KeywordEntity::getDeleted, 0)
                        .ne(KeywordEntity::getId, entity.id));

                if (duplicateCount != null && duplicateCount > 0) {
                    throw new BizException("关键词已存在");
                }

                entity.word = newWord;
            }
        }

        if (StringUtils.hasText(request.category())) entity.category = request.category();
        if (StringUtils.hasText(request.status())) entity.status = request.status();
        if (request.searchVolume() != null) entity.searchVolume = request.searchVolume();
        if (request.competition() != null) entity.competition = request.competition();
        if (request.trend() != null) entity.trend = request.trend();
        if (StringUtils.hasText(request.intentStage())) entity.intentStage = request.intentStage();
        if (StringUtils.hasText(request.cluster())) entity.cluster = request.cluster();
        if (request.intentScore() != null) entity.intentScore = request.intentScore();
        if (StringUtils.hasText(request.targetPrompt())) entity.targetPrompt = request.targetPrompt();

        updateById(entity);
        return KeywordResponse.from(entity);
    }

    public void delete(String id) {
        KeywordEntity entity = loadForCurrentTenant(id);
        removeById(entity);
    }

    private KeywordEntity loadForCurrentTenant(String id) {
        Long keywordId = parseId(id);
        Long tenantId = tenantGuard.requireTenantId();

        KeywordEntity entity = getOne(new LambdaQueryWrapper<KeywordEntity>()
                .eq(KeywordEntity::getId, keywordId)
                .eq(KeywordEntity::getTenantId, tenantId)
                .eq(KeywordEntity::getDeleted, 0));

        if (entity == null) {
            throw new BizException("关键词不存在");
        }

        return entity;
    }

    private Long parseId(String id) {
        try {
            return Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("关键词ID格式不正确");
        }
    }
}
