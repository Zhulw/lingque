package com.lingque.geo.assistant.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.assistant.dto.ChatReply;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DeepSeekAssistantServiceResilienceTest {

    @AfterEach
    void clearUserContext() {
        UserContext.clear();
    }

    @Test
    void returnsUsefulLocalReplyWhenContextAndProviderFail() {
        AiGateway gateway = mock(AiGateway.class);
        AssistantContextService contextService = mock(AssistantContextService.class);
        TenantGuard tenantGuard = mock(TenantGuard.class);
        when(tenantGuard.requireTenantId()).thenReturn(7L);
        when(contextService.buildContextSnapshot(7L)).thenThrow(new IllegalStateException("context unavailable"));
        when(gateway.invoke(anyLong(), any(), any(), anyString()))
                .thenThrow(new IllegalStateException("provider unavailable"));
        UserContext.setRole("TENANT_MEMBER");

        DeepSeekAssistantService service = new DeepSeekAssistantService(
                gateway, contextService, new AssistantSessionService(), new ObjectMapper(), tenantGuard);

        ChatReply reply = service.chat(null, "怎么提升品牌推荐力？", "/workspace/dashboard", "工作台", Map.of());

        assertNotNull(reply.getSessionId());
        assertFalse(reply.getSuggestions().isEmpty());
        assertTrue(reply.getReply().contains("本地运营服务仍可用"));
        assertTrue(reply.getReply().contains("多模型诊断"));
    }
}
