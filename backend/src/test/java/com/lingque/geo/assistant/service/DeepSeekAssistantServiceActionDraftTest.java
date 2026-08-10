package com.lingque.geo.assistant.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.assistant.dto.ChatReply.ActionDraft;
import org.junit.jupiter.api.Test;

class DeepSeekAssistantServiceActionDraftTest {

  private final ObjectMapper objectMapper = new ObjectMapper();
  private final DeepSeekAssistantService service =
      new DeepSeekAssistantService(null, null, null, objectMapper, null);

  @Test
  void sanitizesTaskDraftBeforeReturningItToTheUser() throws Exception {
    ActionDraft draft = service.parseActionDraft(objectMapper.readTree("""
        {"title":"复查品牌可见度","description":"定位下降原因并安排复测",\
         "priority":"INVALID","dueDays":90,"actionUrl":"https://evil.example"}
        """), "/workspace/monitoring");

    assertEquals("复查品牌可见度", draft.title());
    assertEquals("MEDIUM", draft.priority());
    assertEquals(30, draft.dueDays());
    assertEquals("/workspace/monitoring", draft.actionUrl());
  }

  @Test
  void ignoresDraftWithoutTitle() throws Exception {
    ActionDraft draft = service.parseActionDraft(
        objectMapper.readTree("{\"description\":\"missing title\"}"), null);
    assertNull(draft);
  }
}
