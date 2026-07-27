package com.lingque.geo.assistant.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AssistantSessionServiceTest {

  @Test
  void doesNotReuseConversationHistoryAcrossTenants() {
    AssistantSessionService service = new AssistantSessionService();

    String tenantOneSession = service.resolveSessionId(1L, null);
    service.addUserMessage(1L, tenantOneSession, "tenant-one-secret");

    String tenantTwoSession = service.resolveSessionId(2L, tenantOneSession);

    assertNotEquals(tenantOneSession, tenantTwoSession);
    assertTrue(service.getHistory(2L, tenantTwoSession).isEmpty());
    assertEquals(
        "tenant-one-secret",
        service.getHistory(1L, tenantOneSession).getFirst().content()
    );
  }
}
