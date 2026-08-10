package com.lingque.geo.acquisition.controller;

import com.lingque.geo.acquisition.service.AcquisitionPlatformOAuthService;
import com.lingque.geo.acquisition.service.AcquisitionPlatformOAuthService.AuthorizationStart;
import com.lingque.geo.acquisition.service.AcquisitionPlatformOAuthService.CredentialRequest;
import com.lingque.geo.acquisition.service.AcquisitionPlatformOAuthService.PlatformTemplate;
import com.lingque.geo.acquisition.service.AcquisitionPlatformOAuthService.TemplateRequest;
import com.lingque.geo.acquisition.service.AcquisitionPlatformOAuthService.TenantPlatform;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AcquisitionPlatformOAuthController {
    private final AcquisitionPlatformOAuthService service;
    @Value("${lingque.backend-base-url:http://localhost:4000}") private String frontendBaseUrl;
    public AcquisitionPlatformOAuthController(AcquisitionPlatformOAuthService service) { this.service = service; }

    @GetMapping("/platform/acquisition-platforms")
    public ApiResponse<List<PlatformTemplate>> templates() { return ApiResponse.ok(service.listTemplates()); }
    @PutMapping("/platform/acquisition-platforms/{platform}")
    public ApiResponse<PlatformTemplate> updateTemplate(@PathVariable String platform, @Valid @RequestBody TemplateRequest request) {
        return ApiResponse.ok(service.updateTemplate(platform, request));
    }
    @GetMapping("/acquisition/platforms")
    public ApiResponse<List<TenantPlatform>> tenantPlatforms() { return ApiResponse.ok(service.listTenantPlatforms()); }
    @PutMapping("/acquisition/platforms/{platform}/credentials")
    public ApiResponse<TenantPlatform> credential(@PathVariable String platform, @Valid @RequestBody CredentialRequest request) {
        return ApiResponse.ok(service.saveCredential(platform, request));
    }
    @PostMapping("/acquisition/platforms/{platform}/authorize")
    public ApiResponse<AuthorizationStart> authorize(@PathVariable String platform) { return ApiResponse.ok(service.startAuthorization(platform)); }
    @DeleteMapping("/acquisition/platforms/{platform}/connection")
    public ApiResponse<Void> disconnect(@PathVariable String platform) { service.disconnect(platform); return ApiResponse.ok(null); }

    @GetMapping("/acquisition/oauth/{platform}/callback")
    public void callback(@PathVariable String platform, @RequestParam(required = false) String code,
                         @RequestParam(required = false) String state, @RequestParam(required = false) String error,
                         HttpServletResponse response) throws Exception {
        String status = "success"; String message = "平台授权成功";
        try {
            if (error != null) throw new IllegalArgumentException("平台拒绝了授权：" + error);
            service.handleCallback(platform, code, state);
        } catch (Exception ex) {
            status = "failed"; message = ex.getMessage() == null ? "平台授权失败" : ex.getMessage();
        }
        String target = frontendBaseUrl.replaceAll("/+$", "") + "/workspace/acquisition?authorization=" + status
                + "&platform=" + URLEncoder.encode(platform, StandardCharsets.UTF_8)
                + "&message=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
        response.sendRedirect(target);
    }
}
