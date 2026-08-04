package com.lingque.geo.automation;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.automation.dto.*;
import com.lingque.geo.automation.entity.AutomationEntity;
import com.lingque.geo.automation.entity.AutomationRunEntity;
import com.lingque.geo.automation.executor.AutomationExecutor;
import com.lingque.geo.automation.mapper.AutomationMapper;
import com.lingque.geo.automation.mapper.AutomationRunMapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AutomationService extends ServiceImpl<AutomationMapper, AutomationEntity> {

    private final AutomationExecutor automationExecutor;
    private final AutomationRunMapper automationRunMapper;
    private final TenantGuard tenantGuard;

    public AutomationService(
            AutomationExecutor automationExecutor,
            AutomationRunMapper automationRunMapper,
            TenantGuard tenantGuard
    ) {
        this.automationExecutor = automationExecutor;
        this.automationRunMapper = automationRunMapper;
        this.tenantGuard = tenantGuard;
    }

    public AutomationResponse create(AutomationCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

        AutomationEntity entity = new AutomationEntity();
        entity.tenantId = tenantId;
        entity.userId = tenantGuard.requireUserId();
        entity.name = request.name();
        entity.description = request.description();
        entity.triggerType = request.triggerType();
        entity.triggerConfig = request.triggerConfig();
        entity.actionType = request.actionType();
        entity.actionConfig = request.actionConfig();
        entity.status = StringUtils.hasText(request.status()) ? request.status() : "INACTIVE";
        entity.runCount = 0L;
        entity.successCount = 0L;
        entity.failCount = 0L;
        entity.deleted = 0;

        save(entity);
        return AutomationResponse.from(entity);
    }

    public AutomationResponse getById(String id) {
        Long automationId;
        try {
            automationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("任务ID格式不正确");
        }

        return AutomationResponse.from(loadForCurrentTenant(automationId));
    }

    public PageResponse<AutomationResponse> page(long pageNo, long pageSize, String status) {
        LambdaQueryWrapper<AutomationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AutomationEntity::getDeleted, 0);

        Long tenantId = tenantGuard.requireTenantId();
        wrapper.eq(AutomationEntity::getTenantId, tenantId);
        wrapper.eq(AutomationEntity::getUserId, tenantGuard.requireUserId());

        if (StringUtils.hasText(status)) {
            wrapper.eq(AutomationEntity::getStatus, status);
        }

        wrapper.orderByDesc(AutomationEntity::getCreatedAt);

        Page<AutomationEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

        List<AutomationResponse> records = resultPage.getRecords()
            .stream()
            .map(AutomationResponse::from)
            .toList();

        return PageResponse.of(
            resultPage.getCurrent(),
            resultPage.getSize(),
            resultPage.getTotal(),
            records
        );
    }

    public AutomationResponse update(String id, AutomationUpdateRequest request) {
        Long automationId;
        try {
            automationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("任务ID格式不正确");
        }

        AutomationEntity entity = loadForCurrentTenant(automationId);

        if (StringUtils.hasText(request.name())) {
            entity.name = request.name();
        }
        if (request.description() != null) {
            entity.description = request.description();
        }
        if (StringUtils.hasText(request.triggerType())) {
            entity.triggerType = request.triggerType();
        }
        if (request.triggerConfig() != null) {
            entity.triggerConfig = request.triggerConfig();
        }
        if (StringUtils.hasText(request.actionType())) {
            entity.actionType = request.actionType();
        }
        if (request.actionConfig() != null) {
            entity.actionConfig = request.actionConfig();
        }
        if (StringUtils.hasText(request.status())) {
            entity.status = request.status();
        }

        updateById(entity);
        return AutomationResponse.from(entity);
    }

    public void delete(String id) {
        Long automationId;
        try {
            automationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("任务ID格式不正确");
        }

        AutomationEntity entity = loadForCurrentTenant(automationId);

        entity.deleted = 1;
        updateById(entity);
    }

    /**
     * 手动触发执行自动化任务
     */
    public AutomationRunEntity executeNow(String id) {
        Long automationId;
        try {
            automationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("任务ID格式不正确");
        }

        AutomationEntity entity = loadForCurrentTenant(automationId);

        return automationExecutor.execute(entity);
    }

    /**
     * 启用自动化任务
     */
    public AutomationResponse enable(String id) {
        Long automationId;
        try {
            automationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("任务ID格式不正确");
        }

        AutomationEntity entity = loadForCurrentTenant(automationId);

        entity.isActive = true;
        entity.status = "ACTIVE";
        updateById(entity);

        return AutomationResponse.from(entity);
    }

    /**
     * 禁用自动化任务
     */
    public AutomationResponse disable(String id) {
        Long automationId;
        try {
            automationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("任务ID格式不正确");
        }

        AutomationEntity entity = loadForCurrentTenant(automationId);

        entity.isActive = false;
        entity.status = "INACTIVE";
        updateById(entity);

        return AutomationResponse.from(entity);
    }

    /**
     * 获取任务的执行历史记录
     */
    public PageResponse<AutomationRunEntity> getExecutionHistory(
            String id,
            long pageNo,
            long pageSize
    ) {
        Long automationId;
        try {
            automationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("任务ID格式不正确");
        }

        Long tenantId = tenantGuard.requireTenantId();
        loadForCurrentTenant(automationId);

        LambdaQueryWrapper<AutomationRunEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AutomationRunEntity::getAutomationId, automationId);
        wrapper.eq(AutomationRunEntity::getTenantId, tenantId);
        wrapper.orderByDesc(AutomationRunEntity::getCreatedAt);

        Page<AutomationRunEntity> resultPage = new Page<>(pageNo, pageSize);
        automationRunMapper.selectPage(resultPage, wrapper);

        return PageResponse.of(
                resultPage.getCurrent(),
                resultPage.getSize(),
                resultPage.getTotal(),
                resultPage.getRecords()
        );
    }

    private AutomationEntity loadForCurrentTenant(Long automationId) {
        Long tenantId = tenantGuard.requireTenantId();
        AutomationEntity entity = getOne(new LambdaQueryWrapper<AutomationEntity>()
                .eq(AutomationEntity::getId, automationId)
                .eq(AutomationEntity::getTenantId, tenantId)
                .eq(AutomationEntity::getUserId, tenantGuard.requireUserId())
                .eq(AutomationEntity::getDeleted, 0));
        if (entity == null) {
            throw new BizException("任务不存在");
        }
        return entity;
    }
}
