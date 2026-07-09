package com.lingque.geo.ai.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AiChatRequestTest {

    @Test
    void shouldDefaultMessagesToEmptyList() {
        AiChatRequest request = new AiChatRequest("system", "user");
        assertTrue(request.messages().isEmpty());
    }

    @Test
    void shouldPreserveMessages() {
        List<AiChatMessage> messages = List.of(
            new AiChatMessage("user", "hello"),
            new AiChatMessage("assistant", "hi")
        );
        AiChatRequest request = new AiChatRequest("system", "user", Map.of(), messages);

        assertEquals(2, request.messages().size());
        assertEquals("hello", request.messages().get(0).content());
    }

    @Test
    void shouldDefensivelyCopyMessages() {
        List<AiChatMessage> messages = new java.util.ArrayList<>();
        messages.add(new AiChatMessage("user", "hello"));
        AiChatRequest request = new AiChatRequest("system", "user", Map.of(), messages);
        messages.add(new AiChatMessage("assistant", "hi"));

        assertEquals(1, request.messages().size());
        assertNotSame(messages, request.messages());
    }
}
