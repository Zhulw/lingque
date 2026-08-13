package com.lingque.geo.assistant.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.acquisition.service.AcquisitionService;
import com.lingque.geo.assistant.dto.ChatReply.ActionDraft;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskCreateRequest;
import com.lingque.geo.collaboration.service.CollaborationService;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.privateops.PrivateDomainService;
import com.lingque.geo.visibility.service.VisibilityRunService;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Stores AI-proposed operations server-side and executes only an explicit, tenant-bound confirmation. */
@Service
public class AssistantActionService {
  private static final Set<String> ALLOWED = Set.of(
      "CREATE_TASK", "CREATE_FOLLOWUP", "START_VISIBILITY_RUN", "CREATE_ACQUISITION_CAMPAIGN");

  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;
  private final TenantGuard guard;
  private final CollaborationService collaborationService;
  private final PrivateDomainService privateDomainService;
  private final VisibilityRunService visibilityRunService;
  private final AcquisitionService acquisitionService;

  public AssistantActionService(JdbcTemplate jdbc, ObjectMapper objectMapper, TenantGuard guard,
      CollaborationService collaborationService, PrivateDomainService privateDomainService,
      VisibilityRunService visibilityRunService, AcquisitionService acquisitionService) {
    this.jdbc = jdbc;
    this.objectMapper = objectMapper;
    this.guard = guard;
    this.collaborationService = collaborationService;
    this.privateDomainService = privateDomainService;
    this.visibilityRunService = visibilityRunService;
    this.acquisitionService = acquisitionService;
  }

  @Transactional
  public ActionDraft prepare(ActionDraft proposal) {
    if (proposal == null || !StringUtils.hasText(proposal.actionType())) return proposal;
    String actionType = proposal.actionType().trim().toUpperCase(Locale.ROOT);
    if (!ALLOWED.contains(actionType)) return proposal.withoutExecutableAction();
    validateParameters(actionType, proposal.parameters());
    long tenantId = guard.requireTenantId();
    long userId = guard.requireUserId();
    String requiredRole = requiredRole(actionType);
    if ("TENANT_ADMIN".equals(requiredRole) && !guard.isTenantAdmin()) {
      return proposal.withoutExecutableAction();
    }
    Long id = jdbc.queryForObject("""
        INSERT INTO assistant_action_draft
          (tenant_id,created_by,action_type,title,description,parameters_json,permission_role)
        VALUES (?,?,?,?,?,?::jsonb,?) RETURNING id
        """, Long.class, tenantId, userId, actionType, proposal.title(), proposal.description(),
        toJson(proposal.parameters()), requiredRole);
    return proposal.asExecutable(id, actionType, requiredRole);
  }

  @Transactional
  public Map<String, Object> execute(long draftId) {
    long tenantId = guard.requireTenantId();
    long userId = guard.requireUserId();
    List<Map<String, Object>> rows = jdbc.queryForList("""
        SELECT * FROM assistant_action_draft
        WHERE id=? AND tenant_id=? AND created_by=? FOR UPDATE
        """, draftId, tenantId, userId);
    if (rows.isEmpty()) throw new BizException("操作草案不存在或不属于当前账号");
    Map<String, Object> row = rows.getFirst();
    String status = String.valueOf(row.get("status"));
    if ("executed".equals(status)) return result(row, true, "该操作已经执行，无需重复提交");
    if (!"pending".equals(status)) throw new BizException("该操作草案当前不可执行");
    OffsetDateTime expiresAt = offsetDateTime(row.get("expires_at"));
    if (expiresAt != null && expiresAt.isBefore(OffsetDateTime.now())) {
      jdbc.update("UPDATE assistant_action_draft SET status='expired',updated_at=NOW() WHERE id=?", draftId);
      throw new BizException("操作草案已过期，请让 AI 顾问重新生成");
    }
    if ("TENANT_ADMIN".equals(row.get("permission_role")) && !guard.isTenantAdmin()) {
      throw new BizException("该操作需要企业管理员确认");
    }

    String type = String.valueOf(row.get("action_type"));
    Map<String, Object> params = parse(row.get("parameters_json"));
    try {
      Object payload = executeAction(type, params);
      String payloadJson = toJson(payload);
      jdbc.update("""
          UPDATE assistant_action_draft SET status='executed',result_json=?::jsonb,
          executed_at=NOW(),updated_at=NOW() WHERE id=?
          """, payloadJson, draftId);
      Map<String, Object> response = new LinkedHashMap<>();
      response.put("draftId", draftId);
      response.put("status", "executed");
      response.put("actionType", type);
      response.put("message", successMessage(type));
      response.put("result", payload);
      response.put("actionUrl", actionUrl(type, payload));
      return response;
    } catch (RuntimeException error) {
      jdbc.update("UPDATE assistant_action_draft SET error_message=?,updated_at=NOW() WHERE id=?",
          safe(error.getMessage()), draftId);
      throw error;
    }
  }

  private Object executeAction(String type, Map<String, Object> p) {
    return switch (type) {
      case "CREATE_TASK" -> collaborationService.createTask(new TaskCreateRequest(
          text(p, "title"), optional(p, "description"), longOrNull(p.get("assigneeId")), dueAt(p), null));
      case "CREATE_FOLLOWUP" -> privateDomainService.createFollowup(new PrivateDomainService.FollowupRequest(
          requiredLong(p, "customerId"), longOrNull(p.get("conversationId")), text(p, "title"),
          OffsetDateTime.parse(dueAt(p)), optional(p, "priority"), optional(p, "reason")));
      case "START_VISIBILITY_RUN" -> visibilityRunService.startRun(requiredLong(p, "runId"));
      case "CREATE_ACQUISITION_CAMPAIGN" -> acquisitionService.createCampaign(new AcquisitionService.CampaignRequest(
          text(p, "name"), text(p, "type"), text(p, "platform"), optional(p, "keywords"),
          optional(p, "city"), intOrNull(p.get("radiusKm")), optional(p, "targetIndustry"),
          optional(p, "watchAccounts"), optional(p, "messageTemplate"), false));
      default -> throw new BizException("不支持的 AI 顾问操作");
    };
  }

  private void validateParameters(String type, Map<String, Object> p) {
    Map<String, Object> values = p == null ? Map.of() : p;
    switch (type) {
      case "CREATE_TASK" -> require(values, "title");
      case "CREATE_FOLLOWUP" -> { require(values, "customerId"); require(values, "title"); }
      case "START_VISIBILITY_RUN" -> require(values, "runId");
      case "CREATE_ACQUISITION_CAMPAIGN" -> {
        require(values, "name"); require(values, "type"); require(values, "platform");
      }
      default -> throw new BizException("不支持的 AI 顾问操作");
    }
  }

  private void require(Map<String, Object> p, String key) {
    if (p.get(key) == null || !StringUtils.hasText(String.valueOf(p.get(key)))) {
      throw new BizException("AI 操作草案缺少参数：" + key);
    }
  }

  private String requiredRole(String type) {
    return "CREATE_ACQUISITION_CAMPAIGN".equals(type) ? "TENANT_ADMIN" : "TENANT_MEMBER";
  }

  private String successMessage(String type) {
    return switch (type) {
      case "CREATE_TASK" -> "协作任务已创建";
      case "CREATE_FOLLOWUP" -> "客户跟进已安排";
      case "START_VISIBILITY_RUN" -> "AI 可见度检测已启动";
      case "CREATE_ACQUISITION_CAMPAIGN" -> "获客任务草稿已创建，启动前仍需检查官方授权";
      default -> "操作已完成";
    };
  }

  private String actionUrl(String type, Object ignored) {
    return switch (type) {
      case "CREATE_TASK" -> "/workspace/collaboration";
      case "CREATE_FOLLOWUP" -> "/workspace/private-domain";
      case "START_VISIBILITY_RUN" -> "/workspace/monitoring/runs";
      case "CREATE_ACQUISITION_CAMPAIGN" -> "/workspace/acquisition";
      default -> "/workspace/dashboard";
    };
  }

  private Map<String, Object> result(Map<String, Object> row, boolean replayed, String message) {
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("draftId", row.get("id"));
    response.put("status", row.get("status"));
    response.put("actionType", row.get("action_type"));
    response.put("message", message);
    response.put("replayed", replayed);
    response.put("result", parse(row.get("result_json")));
    response.put("actionUrl", actionUrl(String.valueOf(row.get("action_type")), null));
    return response;
  }

  private String dueAt(Map<String, Object> p) {
    Object raw = p.get("dueAt");
    if (raw != null && StringUtils.hasText(String.valueOf(raw))) return String.valueOf(raw);
    int days = intOrNull(p.get("dueDays")) == null ? 3 : Math.max(1, Math.min(30, intOrNull(p.get("dueDays"))));
    return OffsetDateTime.now().plusDays(days).withHour(18).withMinute(0).withSecond(0).withNano(0).toString();
  }

  private String text(Map<String, Object> p, String key) { require(p, key); return safe(String.valueOf(p.get(key))); }
  private String optional(Map<String, Object> p, String key) { Object v=p.get(key); return v==null?null:safe(String.valueOf(v)); }
  private Long requiredLong(Map<String, Object> p, String key) { require(p,key); Long v=longOrNull(p.get(key)); if(v==null)throw new BizException("参数格式不正确："+key); return v; }
  private Long longOrNull(Object v) { try{return v==null?null:Long.valueOf(String.valueOf(v));}catch(Exception e){return null;} }
  private Integer intOrNull(Object v) { try{return v==null?null:Integer.valueOf(String.valueOf(v));}catch(Exception e){return null;} }
  private OffsetDateTime offsetDateTime(Object value) {
    if (value instanceof OffsetDateTime dateTime) return dateTime;
    if (value instanceof java.sql.Timestamp timestamp) return timestamp.toInstant().atOffset(java.time.ZoneOffset.UTC);
    try { return value == null ? null : OffsetDateTime.parse(String.valueOf(value)); }
    catch (Exception ignored) { return null; }
  }
  private String safe(String v) { if(v==null)return ""; String s=v.trim(); return s.length()>4000?s.substring(0,4000):s; }
  private String toJson(Object value) { try{return objectMapper.writeValueAsString(value==null?Map.of():value);}catch(Exception e){throw new BizException("操作参数格式不正确");} }
  private Map<String,Object> parse(Object value) { if(value==null)return Map.of(); try{return objectMapper.readValue(String.valueOf(value),new TypeReference<>(){});}catch(Exception e){return Map.of();} }
}
