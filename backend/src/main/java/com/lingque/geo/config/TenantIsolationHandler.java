package com.lingque.geo.config;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.lingque.geo.auth.UserContext;
import java.util.Locale;
import java.util.Set;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

/**
 * Database-level tenant isolation for every MyBatis-Plus query against tenant-owned tables.
 *
 * <p>Anonymous/system jobs keep their existing explicit scoping behaviour. Authenticated tenant
 * users are fail-closed: a missing tenant claim produces {@code tenant_id = -1}. Platform
 * administrators remain the only role allowed to execute cross-tenant MyBatis queries.</p>
 */
public class TenantIsolationHandler implements TenantLineHandler {

  private static final long DENY_ALL_TENANT_ID = -1L;

  private static final Set<String> TENANT_TABLES = Set.of(
      "acquisition_campaign", "acquisition_lead", "acquisition_oauth_state",
      "acquisition_platform_connection", "acquisition_touchpoint", "ai_api_usage",
      "ai_employee_profile", "ai_generation_record", "ai_referral_event", "ai_referral_session",
      "ai_shopping_tracking", "alert_event", "alert_rule", "api_key", "article",
      "article_approval_record", "article_image_task", "article_keyword",
      "article_knowledge_usage", "article_monitoring_record", "article_publish_record",
      "article_recheck_result", "article_recheck_run", "article_version", "assistant_feedback",
      "automation", "automation_run", "autopilot_task", "bot_traffic_event", "brand",
      "brand_image_template", "brand_knowledge_asset", "brand_knowledge_asset_relation",
      "brand_knowledge_item", "brand_profile", "brand_sentiment_record",
      "collaboration_comment", "collaboration_task", "competitor_benchmark",
      "competitor_content_gap", "competitor_profile", "content_health_audit",
      "content_quality_check", "content_source_snapshot", "crawler_result", "crawler_task",
      "cross_border_run", "customer_support_ticket", "eeat_assessment", "eeat_suggestion",
      "enterprise_certification", "enterprise_prospect", "file_record", "geo_growth_experiment", "geo_health_score",
      "geo_locale", "geo_technical_audit", "integration_config", "keyword",
      "keyword_group", "keyword_question_item", "conversion_target", "market_setting", "media_outlet",
      "monitoring_plan", "monitoring_record", "notification", "notification_setting",
      "operation_log", "optimizer_suggestion", "optimizer_task", "private_conversation",
      "private_customer", "private_followup_task", "private_marketing_campaign",
      "private_message", "private_moment_plan", "publishing_task",
      "quota_warning_record", "recharge_order", "report_share_link", "schema_template",
      "site_config", "site_page", "sso_config", "sys_user", "tenant_subscription",
      "tenant_wallet", "transaction", "transaction_record", "usage_quota",
      "user_system_setting", "visibility_api_usage", "visibility_competitor",
      "visibility_competitor_mention", "visibility_job", "visibility_prompt",
      "visibility_provider_config", "visibility_recommendation", "visibility_response",
      "visibility_run", "visibility_source", "wallet", "web_crawl_task"
  );

  @Override
  public Expression getTenantId() {
    Long tenantId = UserContext.getTenantId();
    return new LongValue(tenantId == null ? DENY_ALL_TENANT_ID : tenantId);
  }

  @Override
  public boolean ignoreTable(String tableName) {
    if (!isTenantScopedTable(tableName)) {
      return true;
    }
    if (isPlatformAdmin()) {
      return true;
    }
    if (UserContext.getTenantId() != null) {
      return false;
    }

    // Background schedulers and genuinely public endpoints do not carry an authenticated role
    // and continue to rely on their explicit tenant predicate. An authenticated principal with a
    // missing tenant is denied instead of falling back to an unscoped query.
    String role = UserContext.getRole();
    return role == null || role.isBlank();
  }

  public boolean isTenantScopedTable(String tableName) {
    if (tableName == null || tableName.isBlank()) {
      return false;
    }
    String normalized = tableName.trim().replace("\"", "").toLowerCase(Locale.ROOT);
    int dot = normalized.lastIndexOf('.');
    if (dot >= 0) {
      normalized = normalized.substring(dot + 1);
    }
    return TENANT_TABLES.contains(normalized);
  }

  private boolean isPlatformAdmin() {
    String role = UserContext.getRole();
    if (role == null) {
      return false;
    }
    return "PLATFORM_ADMIN".equals(role.trim().replace('-', '_').toUpperCase(Locale.ROOT));
  }
}
