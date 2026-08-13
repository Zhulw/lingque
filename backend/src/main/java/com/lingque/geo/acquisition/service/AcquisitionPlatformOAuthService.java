package com.lingque.geo.acquisition.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.security.SecretEncryptionService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class AcquisitionPlatformOAuthService {
    private static final List<String> PLATFORMS = List.of("douyin", "kuaishou", "xiaohongshu", "wechat_channels");
    private final JdbcTemplate jdbc;
    private final TenantGuard tenantGuard;
    private final SecretEncryptionService encryption;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${lingque.backend-base-url:http://localhost:4000}")
    private String backendBaseUrl;

    public AcquisitionPlatformOAuthService(JdbcTemplate jdbc, TenantGuard tenantGuard,
                                           SecretEncryptionService encryption, ObjectMapper objectMapper,
                                           RestTemplate restTemplate) {
        this.jdbc = jdbc;
        this.tenantGuard = tenantGuard;
        this.encryption = encryption;
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
    }

    public record TemplateRequest(Boolean enabled, @Size(max = 1000) String authorizationUrl,
            @Size(max = 1000) String tokenUrl, @Size(max = 8) String tokenMethod, @Size(max = 2000) String scopes,
            @Size(max = 80) String clientIdParameter, @Size(max = 80) String clientSecretParameter,
            @Size(max = 160) String accessTokenField, @Size(max = 160) String refreshTokenField,
            @Size(max = 160) String expiresInField, @Size(max = 1000) String officialDocUrl,
            @Size(max = 1000) String integrationNote) {}
    public record PlatformTemplate(String platform, String label, boolean enabled, String authorizationUrl,
            String tokenUrl, String tokenMethod, String scopes, String clientIdParameter, String clientSecretParameter,
            String accessTokenField, String refreshTokenField, String expiresInField, String officialDocUrl,
            String integrationNote, boolean ready) {}
    public record CredentialRequest(@NotBlank @Size(max = 400) String appId,
            @NotBlank @Size(max = 2000) String appSecret) {}
    public record TenantPlatform(String platform, String label, boolean enabled, boolean templateReady,
            String status, String appIdMasked, boolean secretConfigured, String externalAccountName,
            String authorizedAt, String expiresAt, String errorMessage, String callbackUrl, String integrationNote) {}
    public record AuthorizationStart(String authorizationUrl) {}

    public List<PlatformTemplate> listTemplates() {
        tenantGuard.requirePlatformAdmin();
        return jdbc.query("SELECT * FROM acquisition_platform_template ORDER BY platform", this::mapTemplate);
    }

    @Transactional
    public PlatformTemplate updateTemplate(String platformValue, TemplateRequest request) {
        tenantGuard.requirePlatformAdmin();
        String platform = platform(platformValue);
        if (Boolean.TRUE.equals(request.enabled())) {
            validateOfficialHttps(platform, request.authorizationUrl(), "授权地址");
            validateOfficialHttps(platform, request.tokenUrl(), "Token 地址");
        }
        if (StringUtils.hasText(request.officialDocUrl())) validateHttps(request.officialDocUrl(), "官方文档地址");
        String tokenMethod = defaultText(request.tokenMethod(), "POST").toUpperCase(Locale.ROOT);
        if (!List.of("GET", "POST").contains(tokenMethod)) throw new BizException("Token 请求方式仅支持 GET 或 POST");
        jdbc.update("""
                UPDATE acquisition_platform_template SET enabled = ?, authorization_url = ?, token_url = ?, scopes = ?,
                  client_id_parameter = ?, client_secret_parameter = ?, access_token_field = ?, refresh_token_field = ?,
                  expires_in_field = ?, token_method = ?, official_doc_url = ?, integration_note = ?,
                  updated_by = ?, updated_at = NOW() WHERE platform = ?
                """, Boolean.TRUE.equals(request.enabled()), clean(request.authorizationUrl()), clean(request.tokenUrl()),
                clean(request.scopes()), defaultText(request.clientIdParameter(), "client_id"),
                defaultText(request.clientSecretParameter(), "client_secret"),
                defaultText(request.accessTokenField(), "access_token"),
                defaultText(request.refreshTokenField(), "refresh_token"),
                defaultText(request.expiresInField(), "expires_in"), tokenMethod, clean(request.officialDocUrl()),
                clean(request.integrationNote()), tenantGuard.requireUserId(), platform);
        return template(platform);
    }

    public List<TenantPlatform> listTenantPlatforms() {
        long tenantId = tenantGuard.requireTenantId();
        return jdbc.query("""
                SELECT t.*, c.status, c.app_id, c.app_secret_encrypted, c.external_account_name,
                       c.authorized_at, c.expires_at, c.error_message
                FROM acquisition_platform_template t
                LEFT JOIN acquisition_platform_connection c ON c.platform = t.platform AND c.tenant_id = ?
                ORDER BY t.platform
                """, (rs, row) -> mapTenantPlatform(rs), tenantId);
    }

    @Transactional
    public TenantPlatform saveCredential(String platformValue, CredentialRequest request) {
        tenantGuard.requireTenantAdmin();
        long tenantId = tenantGuard.requireTenantId();
        long userId = tenantGuard.requireUserId();
        String platform = platform(platformValue);
        PlatformTemplate template = template(platform);
        if (!template.enabled()) throw new BizException("该平台暂未开放");
        jdbc.update("""
                INSERT INTO acquisition_platform_connection
                  (tenant_id, platform, status, app_id, app_secret_encrypted, created_by, updated_at)
                VALUES (?, ?, 'configured', ?, ?, ?, NOW())
                ON CONFLICT (tenant_id, platform) DO UPDATE SET
                  status = 'configured', app_id = EXCLUDED.app_id,
                  app_secret_encrypted = EXCLUDED.app_secret_encrypted,
                  access_token_encrypted = NULL, refresh_token_encrypted = NULL,
                  authorized_at = NULL, expires_at = NULL, error_message = NULL, updated_at = NOW()
                """, tenantId, platform, request.appId().trim(), encryption.encrypt(request.appSecret().trim()), userId);
        return findTenantPlatform(tenantId, platform);
    }

    @Transactional
    public AuthorizationStart startAuthorization(String platformValue) {
        tenantGuard.requireTenantAdmin();
        long tenantId = tenantGuard.requireTenantId();
        long userId = tenantGuard.requireUserId();
        String platform = platform(platformValue);
        PlatformTemplate template = template(platform);
        if (!template.enabled() || !template.ready()) throw new BizException("平台授权模板尚未由超级管理员配置完成");
        Credential credential = credential(tenantId, platform);
        if (!StringUtils.hasText(credential.appId) || !StringUtils.hasText(credential.secretEncrypted)) {
            throw new BizException("请先填写本企业的 App ID 和 App Secret");
        }
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(
                (UUID.randomUUID() + ":" + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8));
        jdbc.update("DELETE FROM acquisition_oauth_state WHERE expires_at < NOW() OR consumed_at IS NOT NULL");
        jdbc.update("INSERT INTO acquisition_oauth_state (state_hash, tenant_id, user_id, platform, expires_at) VALUES (?, ?, ?, ?, NOW() + INTERVAL '10 minutes')",
                sha256(state), tenantId, userId, platform);
        String redirectUri = callbackUrl(platform);
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(template.authorizationUrl())
                .queryParam("response_type", "code")
                .queryParam(template.clientIdParameter(), credential.appId)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("state", state);
        if (StringUtils.hasText(template.scopes())) builder.queryParam("scope", template.scopes());
        return new AuthorizationStart(builder.build().encode(StandardCharsets.UTF_8).toUriString());
    }

    public void handleCallback(String platformValue, String code, String state) {
        String platform = platform(platformValue);
        if (!StringUtils.hasText(code) || !StringUtils.hasText(state)) throw new BizException("授权回调缺少 code 或 state");
        List<StateEntry> states = jdbc.query("""
                UPDATE acquisition_oauth_state SET consumed_at = NOW()
                WHERE state_hash = ? AND consumed_at IS NULL AND expires_at > NOW()
                RETURNING tenant_id, user_id, platform
                """, (rs, row) -> new StateEntry(rs.getLong("tenant_id"), rs.getLong("user_id"), rs.getString("platform")), sha256(state));
        if (states.isEmpty() || !platform.equals(states.getFirst().platform)) throw new BizException("授权状态无效或已过期，请重新发起授权");
        StateEntry entry = states.getFirst();
        PlatformTemplate template = template(platform);
        Credential credential = credential(entry.tenantId, platform);
        try {
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "authorization_code");
            body.add("code", code);
            body.add(template.clientIdParameter(), credential.appId);
            body.add(template.clientSecretParameter(), encryption.decrypt(credential.secretEncrypted));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            ResponseEntity<String> response;
            if ("GET".equals(template.tokenMethod())) {
                UriComponentsBuilder tokenUri = UriComponentsBuilder.fromUriString(template.tokenUrl());
                body.forEach((key, values) -> values.forEach(value -> tokenUri.queryParam(key, value)));
                response = restTemplate.exchange(tokenUri.build().encode(StandardCharsets.UTF_8).toUri(), HttpMethod.GET,
                        new HttpEntity<>(headers), String.class);
            } else {
                response = restTemplate.exchange(template.tokenUrl(), HttpMethod.POST,
                        new HttpEntity<>(body, headers), String.class);
            }
            if (!response.getStatusCode().is2xxSuccessful() || !StringUtils.hasText(response.getBody())) {
                throw new BizException("平台返回了无效的 Token 响应");
            }
            JsonNode json = objectMapper.readTree(response.getBody());
            String accessToken = textAt(json, template.accessTokenField());
            if (!StringUtils.hasText(accessToken)) throw new BizException("Token 响应缺少 access_token");
            String refreshToken = textAt(json, template.refreshTokenField());
            Long expiresIn = longAt(json, template.expiresInField());
            jdbc.update("""
                    UPDATE acquisition_platform_connection SET status = 'connected', access_token_encrypted = ?,
                      refresh_token_encrypted = ?, token_type = ?, scopes = ?, authorized_at = NOW(),
                      expires_at = CASE WHEN ? IS NULL THEN NULL ELSE NOW() + (? * INTERVAL '1 second') END,
                      error_message = NULL, updated_at = NOW() WHERE tenant_id = ? AND platform = ?
                    """, encryption.encrypt(accessToken), encryption.encrypt(refreshToken), textAt(json, "token_type"),
                    template.scopes(), expiresIn, expiresIn, entry.tenantId, platform);
        } catch (Exception error) {
            jdbc.update("UPDATE acquisition_platform_connection SET status = 'failed', error_message = ?, updated_at = NOW() WHERE tenant_id = ? AND platform = ?",
                    safeMessage(error), entry.tenantId, platform);
            if (error instanceof BizException biz) throw biz;
            throw new BizException("平台授权失败：" + safeMessage(error));
        }
    }

    @Transactional
    public void disconnect(String platformValue) {
        tenantGuard.requireTenantAdmin();
        jdbc.update("""
                UPDATE acquisition_platform_connection SET status = 'disconnected', access_token_encrypted = NULL,
                  refresh_token_encrypted = NULL, authorized_at = NULL, expires_at = NULL, error_message = NULL,
                  updated_at = NOW() WHERE tenant_id = ? AND platform = ?
                """, tenantGuard.requireTenantId(), platform(platformValue));
    }

    private PlatformTemplate template(String platform) {
        List<PlatformTemplate> rows = jdbc.query("SELECT * FROM acquisition_platform_template WHERE platform = ?", this::mapTemplate, platform);
        if (rows.isEmpty()) throw new BizException("平台配置不存在");
        return rows.getFirst();
    }

    private PlatformTemplate mapTemplate(ResultSet rs, int row) throws SQLException {
        String auth = rs.getString("authorization_url"); String token = rs.getString("token_url");
        return new PlatformTemplate(rs.getString("platform"), rs.getString("label"), rs.getBoolean("enabled"),
                auth, token, rs.getString("token_method"), rs.getString("scopes"), rs.getString("client_id_parameter"),
                rs.getString("client_secret_parameter"), rs.getString("access_token_field"),
                rs.getString("refresh_token_field"), rs.getString("expires_in_field"), rs.getString("official_doc_url"),
                rs.getString("integration_note"),
                StringUtils.hasText(auth) && StringUtils.hasText(token));
    }

    private TenantPlatform mapTenantPlatform(ResultSet rs) throws SQLException {
        String platform = rs.getString("platform"); String appId = rs.getString("app_id");
        return new TenantPlatform(platform, rs.getString("label"), rs.getBoolean("enabled"),
                StringUtils.hasText(rs.getString("authorization_url")) && StringUtils.hasText(rs.getString("token_url")),
                defaultText(rs.getString("status"), "not_configured"), mask(appId),
                StringUtils.hasText(rs.getString("app_secret_encrypted")), rs.getString("external_account_name"),
                time(rs.getObject("authorized_at", OffsetDateTime.class)), time(rs.getObject("expires_at", OffsetDateTime.class)),
                rs.getString("error_message"), callbackUrl(platform), rs.getString("integration_note"));
    }

    private TenantPlatform findTenantPlatform(long tenantId, String platform) {
        return jdbc.query("""
                SELECT t.*, c.status, c.app_id, c.app_secret_encrypted, c.external_account_name,
                       c.authorized_at, c.expires_at, c.error_message
                FROM acquisition_platform_template t LEFT JOIN acquisition_platform_connection c
                  ON c.platform = t.platform AND c.tenant_id = ? WHERE t.platform = ?
                """, (rs, row) -> mapTenantPlatform(rs), tenantId, platform).getFirst();
    }

    private Credential credential(long tenantId, String platform) {
        List<Credential> rows = jdbc.query("SELECT app_id, app_secret_encrypted FROM acquisition_platform_connection WHERE tenant_id = ? AND platform = ?",
                (rs, row) -> new Credential(rs.getString(1), rs.getString(2)), tenantId, platform);
        if (rows.isEmpty()) throw new BizException("请先保存本企业的平台应用凭据");
        return rows.getFirst();
    }

    private String platform(String value) { String v = defaultText(value, "").toLowerCase(Locale.ROOT); if (!PLATFORMS.contains(v)) throw new BizException("不支持的平台"); return v; }
    private String callbackUrl(String platform) { return backendBaseUrl.replaceAll("/+$", "") + "/api/v1/acquisition/oauth/" + platform + "/callback"; }
    private void validateOfficialHttps(String platform, String value, String label) {
        validateHttps(value, label);
        try {
            String host = java.net.URI.create(value.trim()).getHost();
            boolean valid = switch (platform) {
                case "douyin" -> "open.douyin.com".equalsIgnoreCase(host);
                case "kuaishou" -> "open.kuaishou.com".equalsIgnoreCase(host);
                case "xiaohongshu" -> host != null && host.endsWith(".xiaohongshu.com");
                case "wechat_channels" -> host != null && (host.endsWith(".weixin.qq.com") || host.endsWith(".qq.com"));
                default -> false;
            };
            if (!valid) throw new BizException(label + "必须使用该平台的官方域名");
        } catch (IllegalArgumentException error) {
            throw new BizException(label + "格式无效");
        }
    }
    private void validateHttps(String value, String label) { if (!StringUtils.hasText(value) || !value.trim().startsWith("https://")) throw new BizException(label + "必须以 https:// 开头"); }
    private String textAt(JsonNode node, String path) { if (!StringUtils.hasText(path)) return null; JsonNode current = node; for (String part : path.split("\\.")) current = current == null ? null : current.get(part); return current == null || current.isNull() ? null : current.asText(); }
    private Long longAt(JsonNode node, String path) { String value = textAt(node, path); try { return StringUtils.hasText(value) ? Long.valueOf(value) : null; } catch (NumberFormatException ignored) { return null; } }
    private String sha256(String value) { try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); } catch (Exception e) { throw new IllegalStateException(e); } }
    private String mask(String value) { if (!StringUtils.hasText(value)) return null; return value.length() <= 6 ? "******" : value.substring(0, 3) + "****" + value.substring(value.length() - 3); }
    private String safeMessage(Exception error) { String message = error.getMessage(); return StringUtils.hasText(message) ? message.substring(0, Math.min(message.length(), 900)) : "未知错误"; }
    private String clean(String value) { return StringUtils.hasText(value) ? value.trim() : null; }
    private String defaultText(String value, String fallback) { return StringUtils.hasText(value) ? value.trim() : fallback; }
    private String time(OffsetDateTime value) { return value == null ? null : value.toString(); }
    private record Credential(String appId, String secretEncrypted) {}
    private record StateEntry(long tenantId, long userId, String platform) {}
}
