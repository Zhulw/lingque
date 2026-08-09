package com.lingque.geo.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.notification.dto.NotificationSettingResponse;
import com.lingque.geo.notification.dto.NotificationSettingUpdateRequest;
import com.lingque.geo.notification.entity.NotificationSettingEntity;
import com.lingque.geo.notification.mapper.NotificationSettingMapper;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.lingque.geo.common.exception.BizException;

@Service
public class NotificationSettingService extends ServiceImpl<NotificationSettingMapper, NotificationSettingEntity> {

    private final TenantGuard tenantGuard;
    private final SecretEncryptionService secretEncryptionService;

    public NotificationSettingService(TenantGuard tenantGuard,
                                      SecretEncryptionService secretEncryptionService) {
        this.tenantGuard = tenantGuard;
        this.secretEncryptionService = secretEncryptionService;
    }

    public NotificationSettingResponse getSettings() {
        Long tenantId = effectiveTenantId();
        return buildResponse(getEntity(tenantId, tenantGuard.requireUserId()));
    }

    public NotificationSettingEntity getEntity(Long tenantId) {
        return getEntity(tenantId, tenantGuard.requireUserId());
    }

    public NotificationSettingEntity getEntity(Long tenantId, Long userId) {
        if (tenantId == null) {
            tenantId = tenantGuard.getTenantIdOrNull();
            if (tenantId == null) {
                tenantId = 0L;
            }
        }
        
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);
        
        NotificationSettingEntity entity = getOne(wrapper, false);
        
        if (entity == null) {
            entity = createDefaultSettings(tenantId, userId);
        }
        
        return entity;
    }

    public NotificationSettingResponse getSettings(Long tenantId) {
        return buildResponse(getEntity(tenantId, tenantGuard.requireUserId()));
    }

    @Transactional
    public NotificationSettingResponse updateSettings(NotificationSettingUpdateRequest request) {
        Long tenantId = effectiveTenantId();
        Long userId = tenantGuard.requireUserId();
        
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);
        
        NotificationSettingEntity entity = getOne(wrapper, false);
        
        if (entity == null) {
            entity = createDefaultSettings(tenantId, userId);
        }
        
        if (request.visibilityChange() != null) {
            entity.setVisibilityChange(request.visibilityChange());
        }
        if (request.competitorReplace() != null) {
            entity.setCompetitorReplace(request.competitorReplace());
        }
        if (request.alertThreshold() != null) {
            entity.setAlertThreshold(request.alertThreshold());
        }
        if (request.emailNotification() != null) {
            entity.setEmailNotification(request.emailNotification());
        }
        if (request.webhookUrl() != null) {
            entity.setWebhookUrl(request.webhookUrl());
        }
        if (request.recipientEmail() != null) {
            entity.setRecipientEmail(request.recipientEmail());
        }
        if (request.smtpHost() != null) {
            entity.setSmtpHost(request.smtpHost());
        }
        if (request.smtpPort() != null) {
            entity.setSmtpPort(request.smtpPort());
        }
        if (request.smtpUsername() != null) {
            entity.setSmtpUsername(request.smtpUsername());
        }
        if (request.smtpPassword() != null && !request.smtpPassword().isBlank()) {
            entity.setSmtpPassword(secretEncryptionService.encrypt(request.smtpPassword().trim()));
        }
        if (request.weeklyDigestEnabled() != null) {
            entity.setWeeklyDigestEnabled(request.weeklyDigestEnabled());
        }

        validateEmailConfiguration(entity);
        
        entity.setUpdatedAt(Timestamp.from(Instant.now()));
        updateById(entity);
        
        return buildResponse(entity);
    }

    private NotificationSettingEntity createDefaultSettings(Long tenantId, Long userId) {
        NotificationSettingEntity entity = new NotificationSettingEntity();
        entity.setTenantId(tenantId);
        entity.setUserId(userId);
        entity.setVisibilityChange(true);
        entity.setCompetitorReplace(true);
        entity.setAlertThreshold(new BigDecimal("10.00"));
        entity.setEmailNotification(false);
        entity.setWeeklyDigestEnabled(false);
        entity.setWebhookUrl(null);
        entity.setDeleted(0);
        
        save(entity);
        return entity;
    }

    private NotificationSettingResponse buildResponse(NotificationSettingEntity entity) {
        return new NotificationSettingResponse(
                entity.getId(),
                entity.getVisibilityChange(),
                entity.getCompetitorReplace(),
                entity.getAlertThreshold(),
                entity.getEmailNotification(),
                entity.getWebhookUrl(),
                entity.getRecipientEmail(),
                entity.getSmtpHost(),
                entity.getSmtpPort(),
                entity.getSmtpUsername(),
                null,
                entity.getSmtpPassword() != null && !entity.getSmtpPassword().isBlank(),
                entity.getWeeklyDigestEnabled()
        );
    }

    public boolean isVisibilityChangeEnabled(Long tenantId) {
        Long userId = tenantGuard.requireUserId();
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);

        NotificationSettingEntity entity = getOne(wrapper, false);
        return entity == null || Boolean.TRUE.equals(entity.getVisibilityChange());
    }

    public boolean isCompetitorReplaceEnabled(Long tenantId) {
        Long userId = tenantGuard.requireUserId();
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);

        NotificationSettingEntity entity = getOne(wrapper, false);
        return entity == null || Boolean.TRUE.equals(entity.getCompetitorReplace());
    }

    private Long effectiveTenantId() {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        return tenantId == null ? 0L : tenantId;
    }

    private void validateEmailConfiguration(NotificationSettingEntity entity) {
        if (!Boolean.TRUE.equals(entity.getEmailNotification())) return;
        if (!StringUtils.hasText(entity.getRecipientEmail())) {
            throw new BizException("启用邮件通知前，请填写收件邮箱");
        }
        if (!StringUtils.hasText(entity.getSmtpHost())
                || !StringUtils.hasText(entity.getSmtpUsername())
                || !StringUtils.hasText(entity.getSmtpPassword())) {
            throw new BizException("启用邮件通知前，请完整填写 SMTP 服务器、账号和授权码");
        }
    }
}
