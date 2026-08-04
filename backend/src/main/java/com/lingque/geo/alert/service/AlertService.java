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
import com.lingque.geo.visibility.VisibilityRunStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
                .eq(AlertRuleEntity::getUserId, tenantGuard.requireUserId())
                .orderByDesc(AlertRuleEntity::getCreatedAt)
        ).stream().map(AlertRuleResponse::from).toList();
    }

    @Transactional
    public AlertRuleResponse createRule(AlertRuleCreateRequest req) {
        Long tenantId = tenantGuard.requireTenantId();
        AlertRuleEntity entity = new AlertRuleEntity();
        entity.setTenantId(tenantId);
        entity.setUserId(tenantGuard.requireUserId());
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
                .eq(AlertRuleEntity::getTenantId, tenantId)
                .eq(AlertRuleEntity::getUserId, tenantGuard.requireUserId()));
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
                .eq(AlertRuleEntity::getTenantId, tenantId)
                .eq(AlertRuleEntity::getUserId, tenantGuard.requireUserId()));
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
                .eq(AlertRuleEntity::getTenantId, tenantId)
                .eq(AlertRuleEntity::getUserId, tenantGuard.requireUserId()));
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
                .in(VisibilityRun::getStatus, VisibilityRunStatus.reportableStatuses())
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
                metricValue = toPercentPoints(lastRun.getBrandMentionRate());
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "品牌可见度下降预警";
                    content = "当前品牌提及率为 " + metricValue + "%，已触发预警阈值 " + rule.getThresholdValue() + "%";
                }
            }
            case "CITATION_LOST" -> {
                metricValue = toPercentPoints(lastRun.getBrandMentionRate());
                if (metricValue.compareTo(BigDecimal.ZERO) == 0) {
                    title = "引用丢失预警";
                    content = "最近一次检测中品牌未被任何 AI 引擎引用";
                }
            }
            case "COMPETITOR_SURGE" -> {
                metricValue = toPercentPoints(lastRun.getCompetitorPressureRate());
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "竞品引用率突增";
                    content = "竞品压力指数达到 " + metricValue + "%，超过阈值 " + rule.getThresholdValue() + "%";
                }
            }
            case "NEW_COMPETITOR" -> {
                String topComp = lastRun.getTopCompetitor();
                if (topComp != null && !topComp.isBlank()) {
                    metricValue = toPercentPoints(lastRun.getCompetitorPressureRate());
                    if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                        title = "新竞品出现";
                        content = "检测到新的竞品「" + topComp + "」在 AI 回答中频繁出现，竞品压力指数 " + metricValue + "%";
                    }
                }
            }
            case "CONTENT_HALLUCINATION" -> {
                BigDecimal mentionRate = toPercentPoints(lastRun.getBrandMentionRate());
                BigDecimal srcCoverage = toPercentPoints(lastRun.getSourceCoverageRate());
                metricValue = mentionRate;
                if (mentionRate.compareTo(rule.getThresholdValue()) < 0
                    && srcCoverage.compareTo(new BigDecimal("30")) > 0) {
                    title = "内容幻觉风险";
                    content = "品牌提及率仅 " + mentionRate + "% 但来源覆盖率 " + srcCoverage + "%，AI 可能对品牌产生了错误描述";
                }
            }
            case "KEYWORD_RANK_DROP" -> {
                metricValue = toPercentPoints(lastRun.getBrandMentionRate());
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "关键词排名下降";
                    content = "品牌在目标关键词的排名出现明显下降，当前提及率为 " + metricValue + "%，低于阈值 " + rule.getThresholdValue() + "%";
                }
            }
            case "SOURCE_DIVERSITY_WARNING" -> {
                metricValue = toPercentPoints(lastRun.getSourceCoverageRate());
                if (compareThreshold(metricValue, rule.getThresholdValue(), rule.getThresholdOperator())) {
                    title = "信源多样性预警";
                    content = "品牌引用信源过于集中，来源覆盖率仅 " + metricValue + "%，建议扩展内容发布渠道";
                }
            }
            case "SEASONAL_FLUCTUATION" -> {
                metricValue = toPercentPoints(lastRun.getBrandMentionRate());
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
            event.setSeverity(computeSeverity(metricValue, rule.getThresholdValue(), rule.getThresholdOperator()));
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

            Long userId = rule.getUserId() != null ? rule.getUserId() : UserContext.getUserId();
            if (userId != null) {
                String level = event.getSeverity().equals("HIGH") ? "HIGH" : "MEDIUM";
                // 闭环4：根据预警类型生成上下文相关的 action 链接，引导用户直达优化入口
                String actionUrl = resolveActionUrl(event.getAlertType(), lastRun.getId(),
                        rule.getTargetCompetitorId(), rule.getId());
                notificationService.pushNotification(
                    tenantId,
                    userId,
                    "ALERT",
                    "[预警] " + title,
                    content,
                    level,
                    "ALERT_EVENT",
                    event.getId(),
                    actionUrl
                );

                // Send email notification if enabled
                sendAlertEmailIfEnabled(tenantId, userId, title, content, event.getSeverity(), event.getAlertType());
            }
        }
    }

    /**
     * 闭环4：根据预警类型返回对应的操作入口链接。
     * 通知不再是"告知性"的，而是"可执行"的——用户点击即可进入对应优化流程。
     */
    private String resolveActionUrl(String alertType, Long runId, Long competitorId, Long ruleId) {
        return switch (alertType) {
            case "VISIBILITY_DROP" -> "/workspace/monitoring/runs/" + (runId != null ? runId : "");
            case "CITATION_LOST" -> "/workspace/content-health";
            case "COMPETITOR_SURGE" -> "/workspace/competitor";
            case "NEW_COMPETITOR" -> "/workspace/competitor?tab=profiles";
            case "CONTENT_HALLUCINATION" -> "/workspace/content-health";
            case "KEYWORD_RANK_DROP" -> "/workspace/content-optimizer";
            case "SOURCE_DIVERSITY_WARNING" -> "/workspace/brand";
            case "SEASONAL_FLUCTUATION" -> "/workspace/dashboard";
            default -> "/workspace/alert?ruleId=" + (ruleId != null ? ruleId : "");
        };
    }

    private void sendAlertEmailIfEnabled(Long tenantId, Long userId, String title, String content,
                                          String severity, String alertType) {
        try {
            NotificationSettingEntity settingEntity = notificationSettingService.getEntity(tenantId, userId);
            if (settingEntity == null || !Boolean.TRUE.equals(settingEntity.getEmailNotification())) {
                return;
            }
            String recipientEmail = settingEntity.getRecipientEmail();
            if (recipientEmail == null || recipientEmail.isBlank()) {
                return;
            }

            String htmlBody = mailService.buildAlertEmailHtml(
                    null, title, content, severity, alertType);
            mailService.sendAlertEmail(recipientEmail, "[灵雀GEO预警] " + title, htmlBody, settingEntity);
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

    private BigDecimal toPercentPoints(BigDecimal ratio) {
        if (ratio == null) {
            return BigDecimal.ZERO;
        }
        return ratio.multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 根据指标值与阈值的偏离程度计算严重等级。
     * 指标值和阈值均使用百分数口径（如 10 表示 10%），按偏离比例判断等级。
     */
    private String computeSeverity(BigDecimal metricValue, BigDecimal thresholdValue, String operator) {
        if (metricValue == null || thresholdValue == null || thresholdValue.compareTo(BigDecimal.ZERO) == 0) {
            return "MEDIUM";
        }
        String op = normalizeOperator(operator);
        boolean isLowerWorse = "LT".equals(op) || "LTE".equals(op);
        BigDecimal deviationRatio = metricValue.divide(thresholdValue, 2, RoundingMode.HALF_UP);
        if (isLowerWorse) {
            // 越低越严重：指标值低于阈值的50%为HIGH
            return deviationRatio.compareTo(new BigDecimal("0.5")) < 0 ? "HIGH" : "MEDIUM";
        } else {
            // 越高越严重：指标值超过阈值的200%为HIGH
            return deviationRatio.compareTo(new BigDecimal("2.0")) > 0 ? "HIGH" : "MEDIUM";
        }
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
