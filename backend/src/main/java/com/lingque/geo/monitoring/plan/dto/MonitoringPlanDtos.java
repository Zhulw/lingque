package com.lingque.geo.monitoring.plan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** 监测计划与市场设置相关数据传输对象 */
public final class MonitoringPlanDtos {

    private MonitoringPlanDtos() {}

    /** 创建监测计划 */
    public record MonitoringPlanCreateRequest(
            @NotBlank(message = "计划名称不能为空")
            @Size(max = 160, message = "计划名称过长")
            String name,

            @NotBlank(message = "品牌名称不能为空")
            @Size(max = 120, message = "品牌名称过长")
            String brandName,

            @Size(max = 255, message = "品牌官网域名过长")
            String brandDomain,

            @NotEmpty(message = "检测问题不能为空")
            List<String> questions,

            List<String> providers,

            @Size(max = 16, message = "监测频率非法")
            String frequency,

            Boolean enabled,

            OffsetDateTime nextRunAt
    ) {}

    /** 更新监测计划 */
    public record MonitoringPlanUpdateRequest(
            @NotBlank(message = "计划名称不能为空")
            @Size(max = 160, message = "计划名称过长")
            String name,

            @NotBlank(message = "品牌名称不能为空")
            @Size(max = 120, message = "品牌名称过长")
            String brandName,

            @Size(max = 255, message = "品牌官网域名过长")
            String brandDomain,

            @NotEmpty(message = "检测问题不能为空")
            List<String> questions,

            List<String> providers,

            @Size(max = 16, message = "监测频率非法")
            String frequency,

            Boolean enabled
    ) {}

    /** 监测计划响应 */
    public record MonitoringPlanResponse(
            Long id,
            String name,
            String brandName,
            String brandDomain,
            List<String> questions,
            List<String> providers,
            String frequency,
            Boolean enabled,
            OffsetDateTime lastRunAt,
            OffsetDateTime nextRunAt,
            Long lastTaskId,
            String lastRunStatus,
            BigDecimal lastCoverageRate,
            String errorMessage,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {}

    /** 市场设置响应 */
    public record MarketSettingResponse(
            List<String> countries,
            List<String> languages,
            List<String> priorityCountries,
            String targetUsers,
            String industry,
            String goals
    ) {}

    /** 更新市场设置 */
    public record MarketSettingUpdateRequest(
            List<String> countries,
            List<String> languages,
            List<String> priorityCountries,
            @Size(max = 255, message = "目标客户描述过长")
            String targetUsers,
            @Size(max = 160, message = "行业方向过长")
            String industry,
            String goals
    ) {}
}
