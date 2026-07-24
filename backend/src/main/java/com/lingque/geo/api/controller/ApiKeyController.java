package com.lingque.geo.api.controller;

import com.lingque.geo.api.service.ApiKeyService;
import com.lingque.geo.common.api.ApiResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/api-keys")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @PostMapping
    public ApiResponse<ApiKeyService.ApiKeyResponse> createApiKey(@RequestBody CreateApiKeyRequest request) {
        return ApiResponse.ok(apiKeyService.createApiKey(request.keyName()));
    }

    @GetMapping
    public ApiResponse<List<ApiKeyService.ApiKeyListResponse>> listApiKeys() {
        return ApiResponse.ok(apiKeyService.listApiKeys());
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> revokeApiKey(@PathVariable Long id) {
        apiKeyService.revokeApiKey(id);
        return ApiResponse.ok(null);
    }

    public record CreateApiKeyRequest(String keyName) {}
}