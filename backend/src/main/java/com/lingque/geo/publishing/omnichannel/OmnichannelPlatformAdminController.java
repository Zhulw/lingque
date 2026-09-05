package com.lingque.geo.publishing.omnichannel;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.publishing.omnichannel.OmnichannelPublishingDtos.PlatformConfigUpdateRequest;
import com.lingque.geo.publishing.omnichannel.OmnichannelPublishingDtos.PlatformConfigView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Platform-wide connector settings; tenant users never see client secrets. */
@RestController
@RequestMapping("/platform/omnichannel")
public class OmnichannelPlatformAdminController {
    private final OmnichannelPublishingService service;
    private final TenantGuard tenantGuard;
    public OmnichannelPlatformAdminController(OmnichannelPublishingService service, TenantGuard tenantGuard) {
        this.service = service;
        this.tenantGuard = tenantGuard;
    }
    @GetMapping("/platforms") public ApiResponse<List<PlatformConfigView>> list() {
        tenantGuard.requirePlatformAdmin();
        return ApiResponse.ok(service.listPlatformConfigs());
    }
    @PutMapping("/platforms/{platform}") public ApiResponse<PlatformConfigView> update(@PathVariable String platform, @Valid @RequestBody PlatformConfigUpdateRequest request) { return ApiResponse.ok(service.updatePlatformConfig(platform, request)); }
}
