package com.lingque.geo.api.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.api.entity.ApiKeyEntity;
import com.lingque.geo.api.mapper.ApiKeyMapper;
import com.lingque.geo.auth.TenantGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class ApiKeyService {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyService.class);

    private final ApiKeyMapper apiKeyMapper;
    private final TenantGuard tenantGuard;

    public ApiKeyService(ApiKeyMapper apiKeyMapper, TenantGuard tenantGuard) {
        this.apiKeyMapper = apiKeyMapper;
        this.tenantGuard = tenantGuard;
    }

    public ApiKeyResponse createApiKey(String keyName) {
        Long tenantId = tenantGuard.requireTenantId();

        String apiKey = generateApiKey();
        String secret = generateSecret();

        ApiKeyEntity entity = new ApiKeyEntity();
        entity.setTenantId(tenantId);
        entity.setKeyName(keyName);
        entity.setApiKey(hashKey(apiKey));
        entity.setSecret(hashKey(secret));
        entity.setStatus("ACTIVE");
        entity.setRateLimit(1000);
        entity.setRateLimitPeriod("HOUR");
        entity.setCreatedAt(Timestamp.valueOf(LocalDateTime.now()));
        entity.setUpdatedAt(Timestamp.valueOf(LocalDateTime.now()));
        entity.setDeleted(0);

        apiKeyMapper.insert(entity);

        return new ApiKeyResponse(entity.getId(), keyName, apiKey, secret, entity.getCreatedAt());
    }

    public List<ApiKeyListResponse> listApiKeys() {
        Long tenantId = tenantGuard.requireTenantId();

        List<ApiKeyEntity> entities = apiKeyMapper.selectList(
                new LambdaQueryWrapper<ApiKeyEntity>()
                        .eq(ApiKeyEntity::getTenantId, tenantId)
                        .eq(ApiKeyEntity::getDeleted, 0)
                        .orderByDesc(ApiKeyEntity::getCreatedAt)
        );

        return entities.stream().map(e -> new ApiKeyListResponse(
                e.getId(),
                e.getKeyName(),
                e.getStatus(),
                e.getRateLimit(),
                e.getCreatedAt()
        )).toList();
    }

    public void revokeApiKey(Long id) {
        Long tenantId = tenantGuard.requireTenantId();

        ApiKeyEntity entity = apiKeyMapper.selectOne(
                new LambdaQueryWrapper<ApiKeyEntity>()
                        .eq(ApiKeyEntity::getId, id)
                        .eq(ApiKeyEntity::getTenantId, tenantId)
                        .eq(ApiKeyEntity::getDeleted, 0)
        );

        if (entity != null) {
            entity.setStatus("REVOKED");
            entity.setUpdatedAt(Timestamp.valueOf(LocalDateTime.now()));
            apiKeyMapper.updateById(entity);
        }
    }

    public boolean validateApiKey(String apiKey, String secret) {
        ApiKeyEntity entity = apiKeyMapper.selectOne(
                new LambdaQueryWrapper<ApiKeyEntity>()
                        .eq(ApiKeyEntity::getApiKey, hashKey(apiKey))
                        .eq(ApiKeyEntity::getSecret, hashKey(secret))
                        .eq(ApiKeyEntity::getStatus, "ACTIVE")
                        .eq(ApiKeyEntity::getDeleted, 0)
        );

        return entity != null;
    }

    public Long getTenantIdByApiKey(String apiKey) {
        ApiKeyEntity entity = apiKeyMapper.selectOne(
                new LambdaQueryWrapper<ApiKeyEntity>()
                        .eq(ApiKeyEntity::getApiKey, hashKey(apiKey))
                        .eq(ApiKeyEntity::getStatus, "ACTIVE")
                        .eq(ApiKeyEntity::getDeleted, 0)
        );

        return entity != null ? entity.getTenantId() : null;
    }

    private String generateApiKey() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String generateSecret() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashKey(String key) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(key.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256 not available", e);
            return key;
        }
    }

    public record ApiKeyResponse(Long id, String keyName, String apiKey, String secret, java.sql.Timestamp createdAt) {}
    public record ApiKeyListResponse(Long id, String keyName, String status, Integer rateLimit, java.sql.Timestamp createdAt) {}
}