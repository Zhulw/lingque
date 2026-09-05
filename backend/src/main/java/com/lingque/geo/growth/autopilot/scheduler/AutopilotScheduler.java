package com.lingque.geo.growth.autopilot.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.growth.autopilot.service.AutopilotService;
import com.lingque.geo.tenant.entity.TenantEntity;
import com.lingque.geo.tenant.mapper.TenantMapper;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 运营智能体扫描调度器。
 *
 * <p>每天 08:30 自动扫描各租户数据，生成优化任务（GEO Autopilot），
 * 由用户在运营智能体面板中确认、执行或取消。
 */
@Component
public class AutopilotScheduler {

    private static final Logger log = LoggerFactory.getLogger(AutopilotScheduler.class);

    private final AutopilotService autopilotService;
    private final TenantMapper tenantMapper;

    public AutopilotScheduler(AutopilotService autopilotService, TenantMapper tenantMapper) {
        this.autopilotService = autopilotService;
        this.tenantMapper = tenantMapper;
    }

    @Scheduled(cron = "0 30 8 * * ?")
    public void scanAllTenants() {
        List<TenantEntity> tenants = tenantMapper.selectList(
                new LambdaQueryWrapper<TenantEntity>().eq(TenantEntity::getDeleted, 0));
        for (TenantEntity tenant : tenants) {
            try {
                var result = autopilotService.scanAndGenerate(tenant.getId(), null);
                if (result.created() > 0) {
                    log.info("运营智能体扫描完成: tenantId={}, scanned={}, created={}, skipped={}",
                            tenant.getId(), result.scanned(), result.created(), result.skipped());
                }
            } catch (Exception e) {
                log.warn("运营智能体扫描失败: tenantId={}, error={}", tenant.getId(), e.getMessage());
            }
        }
    }
}
