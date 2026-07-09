package com.lingque.geo.assistant.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * 运营小助理会话历史管理服务（内存实现）。
 *
 * <p>保存最近 N 轮对话，用于多轮上下文理解。生产环境建议替换为 Redis 或持久化存储。
 */
@Service
public class AssistantSessionService {

    private static final int MAX_HISTORY = 10;
    private static final int MAX_SESSIONS = 1000;

    private final Map<String, List<ChatMessage>> sessions = new ConcurrentHashMap<>();

    /**
     * 获取或创建会话 ID。
     */
    public String resolveSessionId(String sessionId) {
        if (sessionId != null && !sessionId.isBlank() && sessions.containsKey(sessionId)) {
            return sessionId;
        }
        String newSessionId = UUID.randomUUID().toString();
        ensureCapacity();
        sessions.put(newSessionId, new ArrayList<>());
        return newSessionId;
    }

    /**
     * 添加一条用户消息，并返回该会话当前的历史记录。
     */
    public List<ChatMessage> addUserMessage(String sessionId, String content) {
        List<ChatMessage> history = sessions.computeIfAbsent(sessionId, k -> new ArrayList<>());
        history.add(new ChatMessage("user", content));
        trim(history);
        return new ArrayList<>(history);
    }

    /**
     * 添加助理回复。
     */
    public void addAssistantMessage(String sessionId, String content) {
        List<ChatMessage> history = sessions.computeIfAbsent(sessionId, k -> new ArrayList<>());
        history.add(new ChatMessage("assistant", content));
        trim(history);
    }

    /**
     * 获取当前历史（不包含最后一条用户消息，由调用方决定）。
     */
    public List<ChatMessage> getHistory(String sessionId) {
        List<ChatMessage> history = sessions.get(sessionId);
        return history == null ? List.of() : new ArrayList<>(history);
    }

    private void trim(List<ChatMessage> history) {
        while (history.size() > MAX_HISTORY * 2) {
            history.remove(0);
        }
    }

    private void ensureCapacity() {
        while (sessions.size() >= MAX_SESSIONS) {
            String firstKey = sessions.keySet().iterator().next();
            sessions.remove(firstKey);
        }
    }

    public record ChatMessage(String role, String content) {
    }
}
