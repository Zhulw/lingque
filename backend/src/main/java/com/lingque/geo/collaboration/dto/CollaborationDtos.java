package com.lingque.geo.collaboration.dto;

import java.util.List;

/** 团队协作相关数据传输对象 */
public final class CollaborationDtos {

    private CollaborationDtos() {}

    /** 成员选项（@ 提及 / 任务分配） */
    public record MemberItem(
            Long id,
            String username,
            String realName,
            String role
    ) {}

    /** 评论 */
    public record CommentItem(
            Long id,
            String targetType,
            Long targetId,
            Long userId,
            String userName,
            String content,
            List<String> mentionNames,
            String createdAt
    ) {}

    /** 创建评论请求 */
    public record CommentCreateRequest(
            String targetType,
            Long targetId,
            String content
    ) {}

    /** 任务 */
    public record TaskItem(
            Long id,
            String title,
            String description,
            Long assigneeId,
            String assigneeName,
            Long assignerId,
            String assignerName,
            String status,
            String priority,
            String dueAt,
            String completedAt,
            String createdAt
    ) {}

    /** 创建任务请求 */
    public record TaskCreateRequest(
            String title,
            String description,
            Long assigneeId,
            String dueAt,
            String priority
    ) {}

    /** 任务状态更新请求 */
    public record TaskStatusRequest(
            String status
    ) {}

    /** 协作总览 */
    public record CollaborationOverview(
            int openTasks,
            int inProgressTasks,
            int doneTasks,
            int myOpenTasks,
            int totalComments,
            List<TaskItem> recentTasks,
            List<CommentItem> recentComments
    ) {}
}
