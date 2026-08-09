package com.lingque.geo.assistant.dto;

import java.util.List;

/**
 * 运营指导智能体聊天响应
 */
public class ChatReply {

    private String reply;

    /**
     * 会话 ID，前端需在后续请求中回传以保持上下文。
     */
    private String sessionId;

    /**
     * 推荐下一步问题，供用户快捷点击。
     */
    private List<String> suggestions;

    /**
     * 可选的系统内页面跳转地址（如 /workspace/monitoring/runs），前端渲染"去处理"按钮。
     */
    private String actionUrl;

    public ChatReply() {
    }

    public ChatReply(String reply, String sessionId, List<String> suggestions) {
        this.reply = reply;
        this.sessionId = sessionId;
        this.suggestions = suggestions;
    }

    public ChatReply(String reply, String sessionId, List<String> suggestions, String actionUrl) {
        this.reply = reply;
        this.sessionId = sessionId;
        this.suggestions = suggestions;
        this.actionUrl = actionUrl;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(List<String> suggestions) {
        this.suggestions = suggestions;
    }

    public String getActionUrl() {
        return actionUrl;
    }

    public void setActionUrl(String actionUrl) {
        this.actionUrl = actionUrl;
    }
}
