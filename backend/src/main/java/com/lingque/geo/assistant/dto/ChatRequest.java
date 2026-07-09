package com.lingque.geo.assistant.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 运营指导智能体聊天请求
 */
public class ChatRequest {

    @NotBlank(message = "消息内容不能为空")
    private String message;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
