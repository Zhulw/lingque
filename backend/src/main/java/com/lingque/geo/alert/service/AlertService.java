package com.lingque.geo.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.alert.dto.*;
import com.lingque.geo.alert.entity.AlertEventEntity;
import com.lingque.geo.alert.entity.AlertRuleEntity;
import com.lingque.geo.alert.mapper.AlertEventMapper;
import com.lingque.geo.alert.mapper.AlertRuleMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.competitor.entity.CompetitorProfileEntity;
import com.lingque.geo.competitor.mapper.CompetitorProfileMapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.notification.NotificationService;
import com.lingque.geo.notification.MailService;
import com.lingque.geo.notification.NotificationSettingService;
import com.lingque.geo.notification.entity.NotificationSettingEntity;
import com.lingque.geo.visibility.entity.VisibilityRun;
import com.lingque.geo.visibility.mapper.VisibilityRunMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final AlertRuleMapper ruleMapper;
    private final AlertEventMapper eventMapper;
    private final VisibilityRunMapper visibilityRunMapper;
    private final CompetitorProfileMapper competitorProfileMapper;
    private final TenantGuard tenantGuard;
    private final NotificationService notificationService;
    private final MailService mailService;
    private final NotificationSettingService notificationSettingService;

    public AlertService(
            AlertRuleMapper ruleMapper,
            AlertEventMapper eventMapper,
            VisibilityRunMapper visibilityRunMapper,
            CompetitorProfileMapper competitorProfileMapper,
            TenantGuard tenantGuard,
            NotificationService notificationService,
            MailService mailService,
            NotificationSettingService notificationSettingService) {
        this.ruleMapper = ruleMapper;
        this.eventMapper = eventMapper;
        this.visibilityRunMapper = visibilityRunMapper;
        this.competitorProfileMapper = competitorProfileMapper;
        this.tenantGuard = tenantGuard;
        this.notificationService = notificationService;
        this.mailService = mailService;
        this.notificationSettingService = notificationSettingService;
    }

    public List<AlertRuleResponse> listRules() {
        Long tenantId = tenantGuard.requireTenantId();
        return ruleMapper.selectList(
            new LambdaQueryWrapper<AlertRuleEntity>()
                .eq(AlertRuleEntity::getTenantId, tenantId)
                .orderByDesc(AlertRuleEntity::getCreatedAt)
        ).stream().map(AlertRuleResponse::from).toList();
    }

    @Transactional
    public AlertRuleResponse createRule(AlertRuleCreateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();
        AlertRuleEntity entity = new AlertRuleEntity();
        entity.setTenantId(tenantId);
        entity.setName(req.name());
        entity.setAlertType(req.alertType());
        entity.setThresholdValue(req.thresholdValue());
        entity.setThresholdOperator(normalizeOperator(req.thresholdOperator()));
        entity.setTargetCompetitorId(req.targetCompetitorId());
        entity.setNotifyChannel(req.notifyChannel() != null ? req.notifyChannel() : "IN_APP");
        entity.setIsActive(true);
        entity.setCooldownMinutes(req.cooldownMinutes() != null ? req.cooldownMinutes() : 60);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setDeleted(0);
        ruleMapper.insert(entity);
        return AlertRuleResponse.from(entity);
    }

    @Transactional
    public AlertRuleResponse updateRule(Long id, AlertRuleCreateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();
        AlertRuleEntity entity = ruleMapper.selectOne(
            new LambdaQueryWrapper<AlertRuleEntity>()
                .eq(AlertRuleEntity::getId, id)
                .eq(AlertRuleEntity::getTenantId, tenantId));
        if (entity == null) {
            throw new BizException("预警规则不存在");
        }
        entity.setName(req.name());
        entity.setAlertType(req.alertType());
        entity.setThresholdValue(req.thresholdValue());
        if (req.thresholdOperator() != null) entity.setThresholdOperator(normalizeOperator(req.thresholdOperator()));
        entity.setTargetCompetitorId(req.targetCompetitorId());
        if (req.notifyChannel() != null) entity.setNotifyChannel(req.notifyChannel());
        if (req.cooldownMinutes() != null) entity.setCooldownMinutes(req.cooldownMinutes());
        entity.setUpdatedAt(LocalDateTime.now());
        ruleMapper.updateById(entity);
        return AlertRuleResponse.from(entity);
    }

    @Transactional
    public void toggleRule(Long id, boolean active) {
        Long tenantId = tenantGuard.requireTenantId();
        AlertRuleEntity entity = ruleMapper.selectOne(
            new LambdaQueryWrapper<AlertRuleEntity>()
                .eq(AlertRuleEntity::getId, id)
                .eq(AlertRuleEntity::getTenantId, tenantId));
        if (entity == null) {
            throw new BizException("预警规则不存在");
        }
        entity.setIsActive(active);
        entity.setUpdatedAt(LocalDateTime.now());
        ruleMapper.updateById(entity);
    }

    @Transactional
    public int batchToggleRules(boolean active) {
        Long tenantId = tenantGuard.requireTenantId();
        List<AlertRuleEntity> rules = ruleMapper.selectList(
            new LambdaQueryWrapper<AlertRuleEntity>()
                .eq(AlertRuleEntity::getTenantId, tenantId));
        for (AlertRuleEntity rule : rules) {
            rule.setIsActive(active);
            rule.setUpdatedAt(LocalDateTime.now());
            ruleMapper.updateById(rule);
        }
        return rules.size();
    }

    public List<AlertEventResponse> listEvents(String status, int limit) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<AlertEventEntity> wrapper = new LambdaQueryWrapper<AlertEventEntity>()
            .eq(AlertEventEntity::getTenantId, tenantId);
        if (status != null && !status.isBlank()) {
            wrapper.eq(AlertEventEntity::getStatus, status);
        }
        wrapper.orderByDesc(AlertEventEntity::getCreatedAt).last("LIMIT " + limit);
        return eventMapper.selectList(wrapper).stream().map(AlertEventResponse::from).toList();
    }

    @Transactional
    public void acknowledgeEvent(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        AlertEventEntity entity = eventMapper.selectOne(
            new LambdaQueryWrapper<AlertEventEntity>()
                .eq(AlertEventEntity::getId, id)
                .eq(AlertEventEntity::getTenantId, tenantId));
        if (entity == null) {
            throw new BizException("预警事件不存在");
        }
        entity.setStatus("ACKNOWLEDGED");
        entity.setAcknowledgedAt(LocalDateTime.now());
        eventMapper.updateById(entity);
    }

    public long countActiveEvents() {
        Long tenantId = tenantGuard.requireTenantId();
        return eventMapper.selectCount(
            new LambdaQueryWrapper<AlertEventEntity>()
                .eq(AlertEventEntity::getTenantId, tenantId)
                .eq(AlertEventEntity::getStatus, "ACTIVE"));
    }

    @Transactional
    public void evaluateRules(Long tenantId) {
        List<AlertRuleEntity> rules = ruleMapper.selectList(
            new LambdaQueryWrapper<AlertRuleEntity>()
                .eq(AlertRuleEntity::getTenantId, tenantId)
                .eq(AlertRuleEntity::getIsActive, true));

        VisibilityRun lastRun = visibilityRunMapper.selectOne(
            new LambdaQueryWrapper<VisibilityRun>()
                .eq(VisibilityRun::getTenantId, tenantId)
                .in(VisibilityRun::getStatus, "completed", "partial_failed")
                .orderByDesc(VisibilityRun::getCreatedAt)
                .last("LIMIT 1"));

        for (AlertRuleEntity rule : rules) {
            if (rule.getLastTriggeredAt() != null
                && rule.getLastTriggeredAt().plusMinutes(rule.getCooldownMinutes()).isAfter(LocalDateTime.now())) {
                continue;
            }
            evaluateRule(tenantId, rule, lastRun);
        }
    }

    private void evaluateRule(Long tenantId, AlertRuleEntity rule, VisibilityRun lastRun) {
        if (lastRun == null) return;

        BigDecimal metricValue = null;
        String title = null;
        String content = null;

        switch (rule.getAlertType()) {
            case "VISIBILITY_DROP" -> {
                metricValue = lastRun.getBrandMentionRate() != null ? lastRun.getBrandMentionRate() : BigDecimal.ZERO;
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "品牌可见度下降预警";
                    content = "当前品牌提及率为 " + metricValue + "%，已触发预警阈值 " + rule.getThresholdValue() + "%";
                }
            }
            case "CITATION_LOST" -> {
                metricValue = lastRun.getBrandMentionRate() != null ? lastRun.getBrandMentionRate() : BigDecimal.ZERO;
                if (metricValue.compareTo(BigDecimal.ZERO) == 0) {
                    title = "引用丢失预警";
                    content = "最近一次检测中品牌未被任何 AI 引擎引用";
                }
            }
            case "COMPETITOR_SURGE" -> {
                metricValue = lastRun.getCompetitorPressureRate() != null ? lastRun.getCompetitorPressureRate() : BigDecimal.ZERO;
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "竞品引用率突增";
                    content = "竞品压力指数达到 " + metricValue + "%，超过阈值 " + rule.getThresholdValue() + "%";
                }
            }
            case "NEW_COMPETITOR" -> {
                String topComp = lastRun.getTopCompetitor();
                if (topComp != null && !topComp.isBlank()) {
                    metricValue = lastRun.getCompetitorPressureRate() != null ? lastRun.getCompetitorPressureRate() : BigDecimal.ZERO;
                    if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                        title = "新竞品出现";
                        content = "检测到新的竞品「" + topComp + "」在 AI 回答中频繁出现，竞品压力指数 " + metricValue + "%";
                    }
                }
            }
            case "CONTENT_HALLUCINATION" -> {
                BigDecimal mentionRate = lastRun.getBrandMentionRate() != null ? lastRun.getBrandMentionRate() : BigDecimal.ZERO;
                BigDecimal srcCoverage = lastRun.getSourceCoverageRate() != null ? lastRun.getSourceCoverageRate() : BigDecimal.ZERO;
                metricValue = mentionRate;
                if (mentionRate.compareTo(rule.getThresholdValue()) < 0
                    && srcCoverage.compareTo(new BigDecimal("30")) > 0) {
                    title = "内容幻觉风险";
                    content = "品牌提及率仅 " + mentionRate + "% 但来源覆盖率 " + srcCoverage + "%，AI 可能对品牌产生了错误描述";
                }
            }
            case "KEYWORD_RANK_DROP" -> {
                metricValue = lastRun.getBrandMentionRate() != null ? lastRun.getBrandMentionRate() : BigDecimal.ZERO;
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "关键词排名下降";
                    content = "品牌在目标关键词的排名出现明显下降，当前提及率为 " + metricValue + "%，低于阈值 " + rule.getThresholdValue() + "%";
                }
            }
            case "SOURCE_DIVERSITY_WARNING" -> {
                metricValue = lastRun.getSourceCoverageRate() != null ? lastRun.getSourceCoverageRate() : BigDecimal.ZERO;
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "信源多样性预警";
                    content = "品牌引用信源过于集中，来源覆盖率仅 " + metricValue + "%，建议扩展内容发布渠道";
                }
            }
            case "SEASONAL_FLUCTUATION" -> {
                metricValue = lastRun.getBrandMentionRate() != null ? lastRun.getBrandMentionRate() : BigDecimal.ZERO;
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "季节性波动预警";
                    content = "品牌可见度出现季节性下降，当前提及率 " + metricValue + "%，低于预期阈值 " + rule.getThresholdValue() + "%";
                }
            }
            default -> { /* 未知类型跳过 */ }
        }

        if (title != null) {
            AlertEventEntity event = new AlertEventEntity();
            event.setTenantId(tenantId);
            event.setRuleId(rule.getId());
            event.setAlertType(rule.getAlertType());
            event.setTitle(title);
            event.setContent(content);
            event.setSeverity(metricValue != null && metricValue.compareTo(new BigDecimal("50")) > 0 ? "HIGH" : "MEDIUM");
            event.setMetricValue(metricValue);
            event.setThresholdValue(rule.getThresholdValue());
            event.setRelatedRunId(lastRun.getId());
            event.setRelatedCompetitorId(rule.getTargetCompetitorId());
            event.setStatus("ACTIVE");
            event.setCreatedAt(LocalDateTime.now());
            event.setDeleted(0);
            eventMapper.insert(event);

            rule.setLastTriggeredAt(LocalDateTime.now());
            rule.setUpdatedAt(LocalDateTime.now());
            ruleMapper.updateById(rule);

            Long userId = UserContext.getUserId();
            if (userId != null) {
                String level = event.getSeverity().equals("HIGH") ? "HIGH" : "MEDIUM";
                notificationService.pushNotification(
                    tenantId,
                    userId,
                    "ALERT",
                    "[预警] " + title,
                    content,
                    level,
                    "ALERT_EVENT",
                    event.getId(),
                    "/workspace/alert"
                );

                // Send email notification if enabled
                sendAlertEmailIfEnabled(tenantId, title, content, event.getSeverity(), event.getAlertType());
            }
        }
    }

    private void sendAlertEmailIfEnabled(Long tenantId, String title, String content,
                                          String severity, String alertType) {
        try {
            var settingEntity = notificationSettingService.getSettings();
            if (settingEntity == null || !Boolean.TRUE.equals(settingEntity.emailNotification())) {
                return;
            }
            String recipientEmail = settingEntity.recipientEmail();
            if (recipientEmail == null || recipientEmail.isBlank()) {
                return;
            }

            String htmlBody = mailService.buildAlertEmailHtml(
                    null, title, content, severity, alertType);
            mailService.sendAlertEmail(recipientEmail, "[灵雀GEO预警] " + title, htmlBody);
        } catch (Exception e) {
            log.warn("发送预警邮件失败: {}", e.getMessage());
        }
    }

    private boolean compareThreshold(BigDecimal actual, BigDecimal threshold, String operator) {
        if (actual == null || threshold == null) return false;
        String op = normalizeOperator(operator);
        int cmp = actual.compareTo(threshold);
        return switch (op) {
            case "GT" -> cmp > 0;
            case "GTE" -> cmp >= 0;
            case "LT" -> cmp < 0;
            case "LTE" -> cmp <= 0;
            case "EQ" -> cmp == 0;
            default -> false;
        };
    }

    private String normalizeOperator(String operator) {
        if (operator == null) {
            return "GT";
        }
        return switch (operator.trim().toUpperCase()) {
            case "LESS_THAN", "LT" -> "LT";
            case "LESS_THAN_OR_EQUAL", "LTE" -> "LTE";
            case "GREATER_THAN", "GT" -> "GT";
            case "GREATER_THAN_OR_EQUAL", "GTE" -> "GTE";
            case "EQUAL", "EQ" -> "EQ";
            default -> operator.trim().toUpperCase();
        };
    }
}
