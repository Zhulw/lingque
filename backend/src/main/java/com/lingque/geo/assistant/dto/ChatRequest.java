package com.lingque.geo.assistant.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 运营指导智能体聊天请求
 */
public class ChatRequest {

    @NotBlank(message = "消息内容不能为空")
    private String message;

    /**
     * 会话 ID，首次请求可为空，服务端会返回新的会话 ID。
     */
    private String sessionId;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    private String pageUrl;
    private String pageTitle;
    private java.util.Map<String, Object> pageData;

    public String getPageUrl() {
        return pageUrl;
    }

    public void setPageUrl(String pageUrl) {
        this.pageUrl = pageUrl;
    }

    public String getPageTitle() {
        return pageTitle;
    }

    public void setPageTitle(String pageTitle) {
        this.pageTitle = pageTitle;
    }

    public java.util.Map<String, Object> getPageData() {
        return pageData;
    }

    public void setPageData(java.util.Map<String, Object> pageData) {
        this.pageData = pageData;
    }
}
