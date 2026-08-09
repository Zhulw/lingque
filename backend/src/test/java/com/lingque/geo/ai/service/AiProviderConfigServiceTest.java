package com.lingque.geo.ai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.visibility.entity.VisibilityProviderConfig;
import com.lingque.geo.visibility.mapper.VisibilityProviderConfigMapper;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AiProviderConfigServiceTest {

    private VisibilityProviderConfigMapper mapper;
    private SecretEncryptionService encryption;
    private AiProviderConfigService service;

    @BeforeEach
    void setUp() {
        mapper = mock(VisibilityProviderConfigMapper.class);
        encryption = new SecretEncryptionService("test-master-key-that-is-definitely-long-enough");

        AiProviderProperties.ProviderConfig defaults = new AiProviderProperties.ProviderConfig();
        defaults.setBaseUrl("https://provider.example/v1");
        defaults.setModel("default-model");
        defaults.setApiKey("shared-environment-key");
        AiProviderProperties properties = new AiProviderProperties();
        properties.setProviders(Map.of("deepseek", defaults));

        service = new AiProviderConfigService(properties, mapper, new TenantGuard(), encryption);
        UserContext.setUserId(101L);
        UserContext.setTenantId(10L);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void authenticatedUserNeverFallsBackToSharedEnvironmentSecret() {
        when(mapper.selectOne(any())).thenReturn(null);

        AiProviderConfig resolved = service.resolve(null, "deepseek", AiScenario.ASSISTANT);

        assertNull(resolved.apiKey());
        assertEquals("https://provider.example/v1", resolved.baseUrl());
        assertEquals("default-model", resolved.model());
    }

    @Test
    void decryptsCurrentUsersStoredCredential() {
        VisibilityProviderConfig stored = new VisibilityProviderConfig();
        stored.setTenantId(10L);
        stored.setUserId(101L);
        stored.setProvider("deepseek");
        stored.setEnabled(true);
        stored.setApiKeyEncrypted(encryption.encrypt("sk-current-user"));
        stored.setBaseUrl("https://custom.example/v1");
        stored.setModel("custom-model");
        when(mapper.selectOne(any())).thenReturn(stored);

        AiProviderConfig resolved = service.resolve(null, "deepseek", AiScenario.ASSISTANT);

        assertEquals("sk-current-user", resolved.apiKey());
        assertEquals("https://custom.example/v1", resolved.baseUrl());
        assertEquals("custom-model", resolved.model());
    }
}
