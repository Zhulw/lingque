package com.lingque.geo.referral.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class AttributionSiteDtos {

    private AttributionSiteDtos() {}

    public record SiteCreateRequest(
            @NotBlank(message = "官网域名不能为空")
            @Size(max = 255, message = "官网域名过长")
            String domain
    ) {}

    public record SiteItem(
            Long id,
            String domain,
            String siteKey,
            String status,
            boolean installed,
            OffsetDateTime lastEventAt,
            String lastEventType,
            String snippet
    ) {}

    public record SiteBeaconRequest(
            String siteKey,
            String sessionId,
            String pageUrl,
            String pagePath,
            String referer,
            String source,
            String utmSource,
            String utmMedium,
            String utmCampaign,
            String utmContent,
            String eventType,
            String eventName,
            String eventId,
            BigDecimal eventValue,
            String currency,
            String orderId
    ) {}
}
