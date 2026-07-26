package com.lingque.geo.api.controller;

import com.lingque.geo.api.service.ApiKeyService;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api-keys")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<ApiKeyService.ApiKeyResponse> createApiKey(@Valid @RequestBody CreateApiKeyRequest request) {
        return ApiResponse.ok(apiKeyService.createApiKey(request.keyName()));
    }

    @GetMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<List<ApiKeyService.ApiKeyListResponse>> listApiKeys() {
        return ApiResponse.ok(apiKeyService.listApiKeys());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<Void> revokeApiKey(@PathVariable Long id) {
        apiKeyService.revokeApiKey(id);
        return ApiResponse.ok(null);
    }

    public record CreateApiKeyRequest(
        @NotBlank(message = "API Key 名称不能为空")
        @Size(max = 64, message = "API Key 名称不能超过 64 个字符")
        String keyName
    ) {}
}
