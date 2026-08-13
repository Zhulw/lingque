package com.lingque.geo.collaboration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.collaboration.dto.CollaborationDtos.CollaborationOverview;
import com.lingque.geo.collaboration.dto.CollaborationDtos.CommentCreateRequest;
import com.lingque.geo.collaboration.dto.CollaborationDtos.CommentItem;
import com.lingque.geo.collaboration.dto.CollaborationDtos.MemberItem;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskCreateRequest;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskItem;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskStatusRequest;
import com.lingque.geo.collaboration.entity.CollaborationCommentEntity;
import com.lingque.geo.collaboration.entity.CollaborationTaskEntity;
import com.lingque.geo.collaboration.mapper.CollaborationCommentMapper;
import com.lingque.geo.collaboration.mapper.CollaborationTaskMapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.notification.NotificationService;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 团队协作服务：@ 成员评论通知 + 任务分配。
 */
@Service
public class CollaborationService {

    private static final Pattern MENTION_PATTERN = Pattern.compile("@([\\p{L}\\p{N}_\\-]{2,20})");
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CollaborationCommentMapper commentMapper;
    private final CollaborationTaskMapper taskMapper;
    private final SysUserMapper userMapper;
    private final NotificationService notificationService;
    private final TenantGuard tenantGuard;

    public CollaborationService(CollaborationCommentMapper commentMapper,
                                CollaborationTaskMapper taskMapper,
                                SysUserMapper userMapper,
                                NotificationService notificationService,
                                TenantGuard tenantGuard) {
        this.commentMapper = commentMapper;
        this.taskMapper = taskMapper;
        this.userMapper = userMapper;
        this.notificationService = notificationService;
        this.tenantGuard = tenantGuard;
    }

    /** 组织成员列表（用于 @ 与任务分配） */
    public List<MemberItem> members() {
        Long tenantId = tenantGuard.requireTenantId();
        List<SysUserEntity> users = userMapper.selectList(new LambdaQueryWrapper<SysUserEntity>()
                .eq(SysUserEntity::getTenantId, tenantId)
                .eq(SysUserEntity::getDeleted, 0)
                .eq(SysUserEntity::getStatus, "ACTIVE")
                .orderByAsc(SysUserEntity::getRealName));
        return users.stream()
                .map(u -> new MemberItem(u.getId(), u.getUsername(),
                        StringUtils.hasText(u.getRealName()) ? u.getRealName() : u.getUsername(), u.getRole()))
                .toList();
    }

    /** 某对象的评论列表 */
    public List<CommentItem> listComments(String targetType, Long targetId) {
        Long tenantId = tenantGuard.requireTenantId();
        List<CollaborationCommentEntity> comments = commentMapper.selectList(new LambdaQueryWrapper<CollaborationCommentEntity>()
                .eq(CollaborationCommentEntity::getTenantId, tenantId)
                .eq(CollaborationCommentEntity::getDeleted, 0)
                .eq(CollaborationCommentEntity::getTargetType, targetType)
                .eq(CollaborationCommentEntity::getTargetId, targetId)
                .orderByDesc(CollaborationCommentEntity::getCreatedAt)
                .last("LIMIT 100"));
        return comments.stream().map(this::toCommentItem).toList();
    }

    /** 发布评论：解析 @ 成员并发送站内通知 */
    @Transactional
    public CommentItem createComment(CommentCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        if (!StringUtils.hasText(request.content())) {
            throw new BizException("评论内容不能为空");
        }
        if (!StringUtils.hasText(request.targetType()) || request.targetId() == null) {
            throw new BizException("评论对象不能为空");
        }

        SysUserEntity author = userMapper.selectById(userId);
        List<SysUserEntity> members = loadMembers(tenantId);
        List<SysUserEntity> mentioned = resolveMentions(request.content(), members);

        CollaborationCommentEntity entity = new CollaborationCommentEntity();
        entity.setTenantId(tenantId);
        entity.setTargetType(request.targetType());
        entity.setTargetId(request.targetId());
        entity.setUserId(userId);
        entity.setUserName(author == null ? "" : displayName(author));
        entity.setContent(request.content().trim());
        entity.setMentionUserIds(mentioned.stream().map(SysUserEntity::getId).map(String::valueOf).reduce((a, b) -> a + "," + b).orElse(null));
        entity.setMentionNames(mentioned.stream().map(this::displayName).reduce((a, b) -> a + "," + b).orElse(null));
        entity.setDeleted(0);
        entity.setCreatedAt(Timestamp.from(Instant.now()));
        entity.setUpdatedAt(entity.getCreatedAt());
        commentMapper.insert(entity);

        // 通知被 @ 成员（排除本人）
        for (SysUserEntity member : mentioned) {
            if (Objects.equals(member.getId(), userId)) continue;
            notificationService.pushNotification(
                    tenantId, member.getId(), "COLLABORATION_MENTION",
                    "你在协作中被提及",
                    displayName(author) + " 在评论中提到了你：" + abbreviate(request.content(), 80),
                    "MEDIUM", request.targetType(), request.targetId(), "/workspace/collaboration");
        }
        return toCommentItem(entity);
    }

    /** 任务列表 */
    public List<TaskItem> listTasks(String status, Long assigneeId) {
        Long tenantId = tenantGuard.requireTenantId();
        LambdaQueryWrapper<CollaborationTaskEntity> wrapper = new LambdaQueryWrapper<CollaborationTaskEntity>()
                .eq(CollaborationTaskEntity::getTenantId, tenantId)
                .eq(CollaborationTaskEntity::getDeleted, 0);
        if (StringUtils.hasText(status)) wrapper.eq(CollaborationTaskEntity::getStatus, status);
        if (assigneeId != null) wrapper.eq(CollaborationTaskEntity::getAssigneeId, assigneeId);
        wrapper.orderByDesc(CollaborationTaskEntity::getCreatedAt).last("LIMIT 100");
        return taskMapper.selectList(wrapper).stream().map(this::toTaskItem).toList();
    }

    /** 创建任务并通知被分配人 */
    @Transactional
    public TaskItem createTask(TaskCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        if (!StringUtils.hasText(request.title())) {
            throw new BizException("任务标题不能为空");
        }
        SysUserEntity assigner = userMapper.selectById(userId);
        SysUserEntity assignee = request.assigneeId() == null ? null : userMapper.selectById(request.assigneeId());

        CollaborationTaskEntity entity = new CollaborationTaskEntity();
        entity.setTenantId(tenantId);
        entity.setTitle(request.title().trim());
        entity.setDescription(request.description());
        entity.setAssigneeId(request.assigneeId());
        entity.setAssigneeName(assignee == null ? null : displayName(assignee));
        entity.setAssignerId(userId);
        entity.setAssignerName(assigner == null ? "" : displayName(assigner));
        entity.setStatus("OPEN");
        entity.setPriority(normalizePriority(request.priority()));
        entity.setDueAt(parseTimestamp(request.dueAt()));
        entity.setDeleted(0);
        entity.setCreatedAt(Timestamp.from(Instant.now()));
        entity.setUpdatedAt(entity.getCreatedAt());
        taskMapper.insert(entity);

        if (assignee != null && !Objects.equals(assignee.getId(), userId)) {
            notificationService.pushNotification(
                    tenantId, assignee.getId(), "COLLABORATION_TASK",
                    "你收到一个新任务",
                    "「" + entity.getTitle() + "」" + (StringUtils.hasText(request.description()) ? "：" + abbreviate(request.description(), 60) : ""),
                    "HIGH", "TASK", entity.getId(), "/workspace/collaboration");
        }
        return toTaskItem(entity);
    }

    /** 更新任务状态 */
    @Transactional
    public TaskItem updateTaskStatus(Long taskId, TaskStatusRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        String status = request.status();
        if (!List.of("OPEN", "IN_PROGRESS", "DONE", "CANCELLED").contains(status)) {
            throw new BizException("任务状态不合法");
        }
        CollaborationTaskEntity entity = loadTask(tenantId, taskId);
        entity.setStatus(status);
        entity.setCompletedAt("DONE".equals(status) ? Timestamp.from(Instant.now()) : null);
        entity.setUpdatedAt(Timestamp.from(Instant.now()));
        taskMapper.updateById(entity);
        return toTaskItem(entity);
    }

    /** 协作总览 */
    public CollaborationOverview overview() {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        int open = countTasks(tenantId, "OPEN");
        int inProgress = countTasks(tenantId, "IN_PROGRESS");
        int done = countTasks(tenantId, "DONE");
        Long myOpenCount = taskMapper.selectCount(new LambdaQueryWrapper<CollaborationTaskEntity>()
                .eq(CollaborationTaskEntity::getTenantId, tenantId)
                .eq(CollaborationTaskEntity::getDeleted, 0)
                .eq(CollaborationTaskEntity::getAssigneeId, userId)
                .in(CollaborationTaskEntity::getStatus, List.of("OPEN", "IN_PROGRESS")));
        int myOpen = myOpenCount == null ? 0 : myOpenCount.intValue();
        Long totalComments = commentMapper.selectCount(new LambdaQueryWrapper<CollaborationCommentEntity>()
                .eq(CollaborationCommentEntity::getTenantId, tenantId)
                .eq(CollaborationCommentEntity::getDeleted, 0));
        List<TaskItem> recentTasks = taskMapper.selectList(new LambdaQueryWrapper<CollaborationTaskEntity>()
                        .eq(CollaborationTaskEntity::getTenantId, tenantId)
                        .eq(CollaborationTaskEntity::getDeleted, 0)
                        .orderByDesc(CollaborationTaskEntity::getCreatedAt)
                        .last("LIMIT 10"))
                .stream().map(this::toTaskItem).toList();
        List<CommentItem> recentComments = commentMapper.selectList(new LambdaQueryWrapper<CollaborationCommentEntity>()
                        .eq(CollaborationCommentEntity::getTenantId, tenantId)
                        .eq(CollaborationCommentEntity::getDeleted, 0)
                        .orderByDesc(CollaborationCommentEntity::getCreatedAt)
                        .last("LIMIT 10"))
                .stream().map(this::toCommentItem).toList();
        return new CollaborationOverview(open, inProgress, done, myOpen,
                totalComments == null ? 0 : totalComments.intValue(), recentTasks, recentComments);
    }

    // ─── 内部辅助 ──────────────────────────────────────

    private List<SysUserEntity> loadMembers(Long tenantId) {
        return userMapper.selectList(new LambdaQueryWrapper<SysUserEntity>()
                .eq(SysUserEntity::getTenantId, tenantId)
                .eq(SysUserEntity::getDeleted, 0)
                .eq(SysUserEntity::getStatus, "ACTIVE"));
    }

    private List<SysUserEntity> resolveMentions(String content, List<SysUserEntity> members) {
        List<SysUserEntity> result = new ArrayList<>();
        if (!StringUtils.hasText(content)) return result;
        Matcher matcher = MENTION_PATTERN.matcher(content);
        while (matcher.find()) {
            String token = matcher.group(1);
            for (SysUserEntity member : members) {
                if (token.equalsIgnoreCase(member.getUsername())
                        || (StringUtils.hasText(member.getRealName()) && token.equals(member.getRealName()))) {
                    if (result.stream().noneMatch(m -> Objects.equals(m.getId(), member.getId()))) {
                        result.add(member);
                    }
                }
            }
        }
        return result;
    }

    private String displayName(SysUserEntity user) {
        if (user == null) return "";
        return StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername();
    }

    private CollaborationTaskEntity loadTask(Long tenantId, Long taskId) {
        CollaborationTaskEntity entity = taskMapper.selectOne(new LambdaQueryWrapper<CollaborationTaskEntity>()
                .eq(CollaborationTaskEntity::getId, taskId)
                .eq(CollaborationTaskEntity::getTenantId, tenantId)
                .eq(CollaborationTaskEntity::getDeleted, 0));
        if (entity == null) {
            throw new BizException("任务不存在或无权访问");
        }
        return entity;
    }

    private int countTasks(Long tenantId, String status) {
        Long count = taskMapper.selectCount(new LambdaQueryWrapper<CollaborationTaskEntity>()
                .eq(CollaborationTaskEntity::getTenantId, tenantId)
                .eq(CollaborationTaskEntity::getDeleted, 0)
                .eq(CollaborationTaskEntity::getStatus, status));
        return count == null ? 0 : count.intValue();
    }

    private Timestamp parseTimestamp(String value) {
        if (!StringUtils.hasText(value)) return null;
        try {
            return Timestamp.valueOf(value.replace('T', ' ').length() >= 19
                    ? value.replace('T', ' ').substring(0, 19) : value.replace('T', ' '));
        } catch (Exception e) {
            return null;
        }
    }

    private String formatTimestamp(Timestamp value) {
        if (value == null) return null;
        return value.toLocalDateTime().format(DTF);
    }

    private String abbreviate(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    private String normalizePriority(String priority) {
        if ("HIGH".equals(priority) || "LOW".equals(priority)) {
            return priority;
        }
        return "MEDIUM";
    }

    private CommentItem toCommentItem(CollaborationCommentEntity entity) {
        List<String> mentions = new ArrayList<>();
        if (StringUtils.hasText(entity.getMentionNames())) {
            mentions.addAll(List.of(entity.getMentionNames().split(",")));
        }
        return new CommentItem(entity.getId(), entity.getTargetType(), entity.getTargetId(),
                entity.getUserId(), entity.getUserName(), entity.getContent(),
                mentions, formatTimestamp(entity.getCreatedAt()));
    }

    private TaskItem toTaskItem(CollaborationTaskEntity entity) {
        return new TaskItem(entity.getId(), entity.getTitle(), entity.getDescription(),
                entity.getAssigneeId(), entity.getAssigneeName(), entity.getAssignerId(), entity.getAssignerName(),
                entity.getStatus(), entity.getPriority(), formatTimestamp(entity.getDueAt()),
                formatTimestamp(entity.getCompletedAt()), formatTimestamp(entity.getCreatedAt()));
    }
}
