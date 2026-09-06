package com.lingque.geo.publishing.omnichannel;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.publishing.omnichannel.OmnichannelPublishingDtos.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/publishing/omnichannel")
public class OmnichannelPublishingController {
    private final OmnichannelPublishingService service;
    public OmnichannelPublishingController(OmnichannelPublishingService service) { this.service = service; }

    @GetMapping("/platforms") public ApiResponse<List<PlatformConfigView>> platforms() { return ApiResponse.ok(service.listUserPlatformConfigs()); }
    @GetMapping("/accounts") public ApiResponse<List<AccountView>> accounts() { return ApiResponse.ok(service.listAccounts()); }
    @PostMapping("/accounts/assisted") public ApiResponse<AccountView> assisted(@Valid @RequestBody AssistedAccountRequest request) { return ApiResponse.ok(service.createAssistedAccount(request)); }
    @DeleteMapping("/accounts/{id}") public ApiResponse<Void> deleteAccount(@PathVariable String id) { service.deleteAccount(id); return ApiResponse.ok(); }
    @PostMapping("/assistant/pairings") public ApiResponse<AssistantPairingResponse> createPairing(@Valid @RequestBody AssistantPairingRequest request) { return ApiResponse.ok(service.createAssistantPairing(request)); }
    @GetMapping("/assistant/pairings/{pairingId}") public ApiResponse<AssistantPairingStatusResponse> pairing(@PathVariable String pairingId) { return ApiResponse.ok(service.getAssistantPairing(pairingId)); }
    @GetMapping("/assistant/pairings/{pairingId}/public") public ApiResponse<AssistantPairingStatusResponse> publicPairing(@PathVariable String pairingId, @RequestHeader("X-Assistant-Token") String token) { return ApiResponse.ok(service.getAssistantPairingByToken(pairingId, token)); }
    @PostMapping("/assistant/pairings/{pairingId}/status") public ApiResponse<AssistantPairingStatusResponse> pairingStatus(@PathVariable String pairingId, @Valid @RequestBody AssistantStatusUpdateRequest request) { return ApiResponse.ok(service.updateAssistantPairing(pairingId, request)); }
    @GetMapping("/assistant/pairings/{pairingId}/deliveries") public ApiResponse<List<DeliveryView>> assistantDeliveries(@PathVariable String pairingId, @RequestHeader("X-Assistant-Token") String token) { return ApiResponse.ok(service.listAssistantDeliveries(pairingId, token)); }
    @PostMapping("/assistant/pairings/{pairingId}/deliveries/{deliveryId}/status") public ApiResponse<Void> assistantDeliveryStatus(@PathVariable String pairingId, @PathVariable String deliveryId, @Valid @RequestBody AssistantDeliveryStatusRequest request) { service.updateAssistantDeliveryStatus(pairingId, deliveryId, request); return ApiResponse.ok(); }
    @PostMapping("/assistant/pairings/{pairingId}/deliveries/{deliveryId}/confirm") public ApiResponse<Void> assistantConfirm(@PathVariable String pairingId, @PathVariable String deliveryId, @RequestHeader("X-Assistant-Token") String token, @RequestParam String publishUrl) { service.assistantConfirmDelivery(pairingId, token, deliveryId, publishUrl); return ApiResponse.ok(); }
    @PostMapping("/accounts/{id}/check") public ApiResponse<Void> check(@PathVariable String id) { service.checkAccount(id); return ApiResponse.ok(); }
    @GetMapping("/oauth/{platform}/start") public ApiResponse<OAuthStartResponse> start(@PathVariable String platform) { return ApiResponse.ok(service.startOAuth(platform)); }
    @GetMapping("/oauth/{platform}/callback") public ResponseEntity<Void> callback(@PathVariable String platform, @RequestParam(required=false) String code, @RequestParam(required=false) String state, @RequestParam(required=false) String error) {
        return ResponseEntity.status(302).header(HttpHeaders.LOCATION, service.handleOAuthCallback(platform, code, state, error)).build();
    }
    @GetMapping("/douyin/qrcode") public ApiResponse<DouyinQrSessionResponse> douyinQr() { return ApiResponse.ok(service.createDouyinQrSession()); }
    @GetMapping("/douyin/qrcode/status") public ApiResponse<DouyinQrStatusResponse> douyinQrStatus(@RequestParam String sessionId) { return ApiResponse.ok(service.getDouyinQrStatus(sessionId)); }
    @GetMapping("/douyin/qrcode/info") public ApiResponse<DouyinQrSessionInfoResponse> douyinQrInfo(@RequestParam String sessionId) { return ApiResponse.ok(service.getDouyinQrSessionInfo(sessionId)); }
    @PostMapping("/douyin/qrcode/confirm") public ApiResponse<AccountView> douyinQrConfirm(@Valid @RequestBody DouyinQrConfirmRequest request) { return ApiResponse.ok(service.confirmDouyinQrAuth(request)); }
    @PostMapping("/douyin/qrcode/mobile-confirm") public ApiResponse<AccountView> douyinQrMobileConfirm(@Valid @RequestBody DouyinQrConfirmRequest request) { return ApiResponse.ok(service.confirmDouyinQrAuthFromMobile(request)); }
    @PostMapping("/jobs") public ApiResponse<JobView> create(@Valid @RequestBody PublishRequest request) { return ApiResponse.ok(service.createJob(request)); }
    @GetMapping("/jobs") public ApiResponse<List<JobView>> jobs() { return ApiResponse.ok(service.listJobs()); }
    @GetMapping("/jobs/{id}") public ApiResponse<JobView> job(@PathVariable String id) { return ApiResponse.ok(service.getJob(id)); }
    @PostMapping("/jobs/{id}/retry") public ApiResponse<JobView> retry(@PathVariable String id) { return ApiResponse.ok(service.retry(id)); }
    @PostMapping("/deliveries/{id}/confirm") public ApiResponse<JobView> confirm(@PathVariable String id, @RequestParam String publishUrl) { return ApiResponse.ok(service.confirmDelivery(id, publishUrl)); }
}
