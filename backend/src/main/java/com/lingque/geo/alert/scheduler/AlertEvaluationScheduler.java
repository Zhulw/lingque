package com.lingque.geo.alert.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.alert.entity.AlertRuleEntity;
import com.lingque.geo.alert.mapper.AlertRuleMapper;
import com.lingque.geo.alert.service.AlertService;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AlertEvaluationScheduler {

    private static final Logger log = LoggerFactory.getLogger(AlertEvaluationScheduler.class);

    private final AlertService alertService;
    private final AlertRuleMapper alertRuleMapper;

    public AlertEvaluationScheduler(AlertService alertService, AlertRuleMapper alertRuleMapper) {
        this.alertService = alertService;
        this.alertRuleMapper = alertRuleMapper;
    }

    @Scheduled(cron = "0 0 * * * ?")
    public void evaluateAlerts() {
        log.info("开始评估预警规则...");
        List<Long> tenantIds = alertRuleMapper.selectList(
            new LambdaQueryWrapper<AlertRuleEntity>()
                .eq(AlertRuleEntity::getIsActive, true)
                .select(AlertRuleEntity::getTenantId)
        ).stream().map(AlertRuleEntity::getTenantId).distinct().collect(Collectors.toList());

        for (Long tenantId : tenantIds) {
            try {
                alertService.evaluateRules(tenantId);
            } catch (Exception e) {
                log.error("租户 {} 预警评估失败: {}", tenantId, e.getMessage());
            }
        }
        log.info("预警规则评估完成，共处理 {} 个租户", tenantIds.size());
    }
}
