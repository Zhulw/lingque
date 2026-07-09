package com.lingque.geo.assistant.dto;

/**
 * 运营指导智能体聊天响应
 */
public class ChatReply {

    private String reply;

    public ChatReply() {
    }

    public ChatReply(String reply) {
        this.reply = reply;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }
}
