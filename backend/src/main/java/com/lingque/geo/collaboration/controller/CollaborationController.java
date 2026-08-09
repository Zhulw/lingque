package com.lingque.geo.collaboration.controller;

import com.lingque.geo.collaboration.dto.CollaborationDtos.CollaborationOverview;
import com.lingque.geo.collaboration.dto.CollaborationDtos.CommentCreateRequest;
import com.lingque.geo.collaboration.dto.CollaborationDtos.CommentItem;
import com.lingque.geo.collaboration.dto.CollaborationDtos.MemberItem;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskCreateRequest;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskItem;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskStatusRequest;
import com.lingque.geo.collaboration.service.CollaborationService;
import com.lingque.geo.common.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 团队协作：评论 @ 成员通知 + 任务分配 */
@RestController
@RequestMapping("/collaboration")
public class CollaborationController {

    private final CollaborationService collaborationService;

    public CollaborationController(CollaborationService collaborationService) {
        this.collaborationService = collaborationService;
    }

    /** 组织成员列表 */
    @GetMapping("/members")
    public ApiResponse<List<MemberItem>> members() {
        return ApiResponse.ok(collaborationService.members());
    }

    /** 评论列表 */
    @GetMapping("/comments")
    public ApiResponse<List<CommentItem>> comments(@RequestParam String targetType, @RequestParam Long targetId) {
        return ApiResponse.ok(collaborationService.listComments(targetType, targetId));
    }

    /** 发布评论（自动解析 @ 并通知成员） */
    @PostMapping("/comments")
    public ApiResponse<CommentItem> createComment(@RequestBody CommentCreateRequest request) {
        return ApiResponse.ok(collaborationService.createComment(request));
    }

    /** 任务列表 */
    @GetMapping("/tasks")
    public ApiResponse<List<TaskItem>> tasks(@RequestParam(required = false) String status,
                                             @RequestParam(required = false) Long assigneeId) {
        return ApiResponse.ok(collaborationService.listTasks(status, assigneeId));
    }

    /** 创建任务并通知被分配人 */
    @PostMapping("/tasks")
    public ApiResponse<TaskItem> createTask(@RequestBody TaskCreateRequest request) {
        return ApiResponse.ok(collaborationService.createTask(request));
    }

    /** 更新任务状态 */
    @PostMapping("/tasks/{id}/status")
    public ApiResponse<TaskItem> updateTaskStatus(@PathVariable Long id, @RequestBody TaskStatusRequest request) {
        return ApiResponse.ok(collaborationService.updateTaskStatus(id, request));
    }

    /** 协作总览 */
    @GetMapping("/overview")
    public ApiResponse<CollaborationOverview> overview() {
        return ApiResponse.ok(collaborationService.overview());
    }
}
