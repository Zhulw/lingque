package com.lingque.geo.publishing.omnichannel;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.file.service.FileService;
import com.lingque.geo.publishing.omnichannel.OmnichannelPublishingDtos.*;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static java.util.Map.entry;

/**
 * Official-API-first publishing orchestration. Unsupported public capabilities
 * are deliberately represented as assisted publishing instead of fake success.
 */
@Service
public class OmnichannelPublishingService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_IMAGE_BYTES = 20 * 1024 * 1024;
    /** Current user-facing platforms. TOUTIAO remains readable for history only. */
    private static final Set<String> PLATFORMS = Set.of("DOUYIN", "XIAOHONGSHU", "KUAISHOU", "TOUTIAO");
    private static final Set<String> USER_PLATFORMS = Set.of("DOUYIN", "XIAOHONGSHU", "KUAISHOU");
    private record DirectPublishResult(String publishUrl, String externalId) {}

    private final JdbcTemplate jdbc;
    private final TenantGuard tenantGuard;
    private final ObjectMapper mapper;
    private final SecretEncryptionService encryption;
    private final FileService fileService;
    private final RestTemplate restTemplate;
    private final String frontendBaseUrl;
    private final String backendBaseUrl;

    public OmnichannelPublishingService(
            JdbcTemplate jdbc, TenantGuard tenantGuard, ObjectMapper mapper,
            SecretEncryptionService encryption, FileService fileService, RestTemplate restTemplate,
            @Value("${lingque.database.frontend-base-url:http://localhost:3000}") String frontendBaseUrl,
            @Value("${lingque.database.backend-base-url:http://localhost:4000}") String backendBaseUrl) {
        this.jdbc = jdbc;
        this.tenantGuard = tenantGuard;
        this.mapper = mapper;
        this.encryption = encryption;
        this.fileService = fileService;
        this.restTemplate = restTemplate;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
        this.backendBaseUrl = backendBaseUrl.replaceAll("/+$", "") + "/api/v1";
    }

    public List<PlatformConfigView> listPlatformConfigs() {
        return jdbc.query("SELECT * FROM omnichannel_platform_config ORDER BY platform", this::mapPlatform);
    }

    public List<PlatformConfigView> listUserPlatformConfigs() {
        return listPlatformConfigs().stream()
                .filter(item -> USER_PLATFORMS.contains(item.platform()))
                .toList();
    }

    public PlatformConfigView updatePlatformConfig(String platform, PlatformConfigUpdateRequest request) {
        tenantGuard.requirePlatformAdmin();
        String code = normalizePlatform(platform);
        Map<String, Object> current = platformRow(code);
        String capability = text(request.capability(), (String) current.get("capability")).toUpperCase(Locale.ROOT);
        if (!Set.of("DIRECT", "ASSISTED").contains(capability)) {
            throw new BizException("平台发布能力只能是 DIRECT 或 ASSISTED");
        }
        // Only platforms with a tested, platform-specific publisher adapter may
        // be switched to DIRECT.  The generic connector fields are for OAuth
        // configuration, not permission to send an incompatible request shape.
        if ("DIRECT".equals(capability) && !"DOUYIN".equals(code)) {
            throw new BizException("该平台尚未接入官方直发适配器，请保持辅助发布");
        }
        String secret = StringUtils.hasText(request.clientSecret())
                ? encryption.encrypt(request.clientSecret().trim()) : (String) current.get("client_secret");
        jdbc.update("""
                UPDATE omnichannel_platform_config SET enabled=?, capability=?, capability_note=?, docs_url=?,
                    auth_url=?, token_url=?, api_base_url=?, client_id=?, client_secret=?, scopes=?,
                    client_id_param=?, client_secret_param=?, code_param=?, access_token_path=?,
                    refresh_token_path=?, open_id_path=?, expires_in_path=?, max_accounts_per_tenant=?, updated_at=NOW()
                WHERE platform=?
                """, bool(request.enabled(), (Boolean) current.get("enabled")),
                capability,
                text(request.capabilityNote(), (String) current.get("capability_note")),
                text(request.docsUrl(), (String) current.get("docs_url")),
                text(request.authUrl(), (String) current.get("auth_url")),
                text(request.tokenUrl(), (String) current.get("token_url")),
                text(request.apiBaseUrl(), (String) current.get("api_base_url")),
                text(request.clientId(), (String) current.get("client_id")), secret,
                text(request.scopes(), (String) current.get("scopes")),
                text(request.clientIdParam(), (String) current.get("client_id_param")),
                text(request.clientSecretParam(), (String) current.get("client_secret_param")),
                text(request.codeParam(), (String) current.get("code_param")),
                text(request.accessTokenPath(), (String) current.get("access_token_path")),
                text(request.refreshTokenPath(), (String) current.get("refresh_token_path")),
                text(request.openIdPath(), (String) current.get("open_id_path")),
                text(request.expiresInPath(), (String) current.get("expires_in_path")),
                request.maxAccountsPerTenant() == null ? current.get("max_accounts_per_tenant")
                        : Math.max(1, Math.min(50, request.maxAccountsPerTenant())), code);
        return listPlatformConfigs().stream().filter(item -> code.equals(item.platform())).findFirst().orElseThrow();
    }

    public List<AccountView> listAccounts() {
        Long tenantId = tenantGuard.requireTenantId();
        return jdbc.query("""
                SELECT a.*, p.display_name FROM omnichannel_account a
                JOIN omnichannel_platform_config p ON p.platform=a.platform
                WHERE a.tenant_id=? AND a.deleted=0 ORDER BY a.created_at DESC
                """, (rs, row) -> new AccountView(String.valueOf(rs.getLong("id")), rs.getString("platform"),
                rs.getString("display_name"), rs.getString("account_name"), rs.getString("external_account_id"),
                rs.getString("authorization_mode"), rs.getString("auth_status"),
                rs.getObject("expires_at", OffsetDateTime.class), rs.getObject("last_checked_at", OffsetDateTime.class),
                rs.getString("last_error"), rs.getObject("created_at", OffsetDateTime.class)), tenantId);
    }

    public AccountView createAssistedAccount(AssistedAccountRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        String platform = normalizePlatform(request.platform());
        String accountName = request.accountName().trim();
        rejectLegacyPlatform(platform);
        Map<String, Object> config = platformRow(platform);
        if (!Boolean.TRUE.equals(config.get("enabled"))) throw new BizException("该平台暂未启用");
        List<AccountView> existing = listAccounts().stream()
                .filter(a -> platform.equals(a.platform()) && accountName.equalsIgnoreCase(a.accountName())
                        && "LOCAL_ASSISTED".equalsIgnoreCase(a.authorizationMode()))
                .toList();
        if (!existing.isEmpty()) return existing.get(0);
        int count = jdbc.queryForObject("SELECT COUNT(*) FROM omnichannel_account WHERE tenant_id=? AND platform=? AND deleted=0",
                Integer.class, tenantId, platform);
        int max = ((Number) config.get("max_accounts_per_tenant")).intValue();
        if (count >= max) throw new BizException("该平台账号已达到企业上限（" + max + " 个）。请先删除未完成或失效账号，或联系超级管理员调整上限");
        Long id = IdWorker.getId();
        jdbc.update("""
                INSERT INTO omnichannel_account(id,tenant_id,platform,account_name,authorization_mode,auth_status,created_by)
                VALUES(?,?,?,?, 'LOCAL_ASSISTED', 'PENDING', ?)
                """, id, tenantId, platform, accountName, userId);
        return listAccounts().stream().filter(a -> a.id().equals(String.valueOf(id))).findFirst().orElseThrow();
    }

    @Transactional
    public void deleteAccount(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Map<String, Object> account = accountRow(id, tenantId);
        int active = jdbc.queryForObject("""
                SELECT COUNT(*) FROM omnichannel_publish_delivery
                WHERE tenant_id=? AND account_id=? AND status IN
                  ('PENDING','RUNNING','ASSISTED_READY','ASSISTANT_PREPARING','AWAITING_CONFIRMATION')
                """, Integer.class, tenantId, account.get("id"));
        if (active > 0) throw new BizException("该账号仍有进行中的发布任务，请完成或等待任务结束后再删除");
        jdbc.update("UPDATE omnichannel_assistant_pairing SET status='EXPIRED',updated_at=NOW() WHERE tenant_id=? AND account_id=? AND status IN ('WAITING','READY')",
                tenantId, account.get("id"));
        jdbc.update("UPDATE omnichannel_account SET deleted=1,auth_status='AUTH_REQUIRED',updated_at=NOW() WHERE tenant_id=? AND id=?",
                tenantId, account.get("id"));
    }

    /** Create a short-lived pairing record for the local publishing assistant. */
    @Transactional
    public AssistantPairingResponse createAssistantPairing(AssistantPairingRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        String platform = normalizePlatform(request.platform());
        rejectLegacyPlatform(platform);
        Map<String, Object> config = platformRow(platform);
        if (!Boolean.TRUE.equals(config.get("enabled"))) throw new BizException("该平台暂未启用");
        String accountName = request.accountName().trim();
        AccountView account;
        if (StringUtils.hasText(request.accountId())) {
            account = listAccountById(request.accountId(), tenantId);
            if (account == null || !platform.equals(account.platform())) throw new BizException("账号不存在或与当前平台不匹配");
            if (!"LOCAL_ASSISTED".equalsIgnoreCase(account.authorizationMode())) throw new BizException("该账号不支持本机助手重连");
            jdbc.update("UPDATE omnichannel_account SET account_name=?,auth_status='PENDING',last_error=NULL,updated_at=NOW() WHERE id=? AND tenant_id=?",
                    accountName, Long.valueOf(account.id()), tenantId);
            account = listAccountById(account.id(), tenantId);
        } else {
            account = createAssistedAccount(new AssistedAccountRequest(platform, accountName));
            jdbc.update("UPDATE omnichannel_account SET account_name=?,auth_status='PENDING',last_error=NULL,updated_at=NOW() WHERE id=? AND tenant_id=?",
                    accountName, Long.valueOf(account.id()), tenantId);
            account = listAccountById(account.id(), tenantId);
        }
        jdbc.update("UPDATE omnichannel_assistant_pairing SET status='EXPIRED',updated_at=NOW() WHERE tenant_id=? AND account_id=? AND status IN ('WAITING','READY')",
                tenantId, Long.valueOf(account.id()));
        String pairingId = "pair_" + randomToken().substring(0, 24);
        String pairingToken = randomToken();
        OffsetDateTime expires = OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        jdbc.update("""
                INSERT INTO omnichannel_assistant_pairing(pairing_id,tenant_id,user_id,account_id,platform,pairing_token_hash,status,official_url,expires_at)
                VALUES(?,?,?,?,?,?, 'WAITING', ?, ?)
                """, pairingId, tenantId, tenantGuard.requireUserId(), Long.valueOf(account.id()), platform,
                hash(pairingToken), assistedUrl(platform), expires);
        return new AssistantPairingResponse(pairingId, pairingToken, platform, account.platformName(),
                "WAITING", assistedUrl(platform), expires, account.id());
    }

    public AssistantPairingStatusResponse getAssistantPairing(String pairingId) {
        Long tenantId = tenantGuard.requireTenantId();
        Map<String, Object> pairing = assistantPairingRow(pairingId, tenantId);
        return mapAssistantPairing(pairing, listAccountById(String.valueOf(pairing.get("account_id")), tenantId));
    }

    public AssistantPairingStatusResponse getAssistantPairingByToken(String pairingId, String token) {
        Map<String, Object> pairing = assistantPairingByToken(pairingId, token);
        Long tenantId = ((Number) pairing.get("tenant_id")).longValue();
        return mapAssistantPairing(pairing, listAccountById(String.valueOf(pairing.get("account_id")), tenantId));
    }

    /** Status callback used by a local assistant. The one-time token is hashed before lookup. */
    public AssistantPairingStatusResponse updateAssistantPairing(String pairingId, AssistantStatusUpdateRequest request) {
        Map<String, Object> pairing = assistantPairingByToken(pairingId, request.pairingToken());
        if ("EXPIRED".equalsIgnoreCase(String.valueOf(pairing.get("status")))) {
            throw new BizException("该配对已失效，请在网页端重新生成");
        }
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime expires = toOffsetDateTime(pairing.get("expires_at"));
        if (expires != null && expires.isBefore(now)) throw new BizException("配对码已过期，请在网页端重新生成");
        String status = StringUtils.hasText(request.status()) ? request.status().trim().toUpperCase(Locale.ROOT) : "";
        if (!Set.of("WAITING", "READY", "ERROR").contains(status)) throw new BizException("无效的助手状态");
        Long accountId = ((Number) pairing.get("account_id")).longValue();
        Long tenantId = ((Number) pairing.get("tenant_id")).longValue();
        if ("READY".equals(status)) {
            String externalId = StringUtils.hasText(request.externalAccountId()) ? request.externalAccountId().trim() : null;
            OffsetDateTime accountExpiry = request.expiresInSeconds() != null && request.expiresInSeconds() > 0
                    ? now.plusSeconds(Math.min(request.expiresInSeconds(), 60L * 60L * 24L * 365L)) : null;
            jdbc.update("""
                    UPDATE omnichannel_account SET external_account_id=COALESCE(?,external_account_id),
                      expires_at=COALESCE(?,expires_at), auth_status='READY', last_checked_at=NOW(), last_error=NULL, updated_at=NOW()
                    WHERE id=? AND tenant_id=? AND deleted=0
                    """, externalId, accountExpiry, accountId, tenantId);
        } else if ("ERROR".equals(status)) {
            jdbc.update("UPDATE omnichannel_account SET auth_status='ERROR',last_error=?,last_checked_at=NOW(),updated_at=NOW() WHERE id=? AND tenant_id=? AND deleted=0",
                    truncate(request.errorMessage(), 500), accountId, tenantId);
        }
        jdbc.update("UPDATE omnichannel_assistant_pairing SET status=?,expires_at=CASE WHEN ?='READY' THEN NOW() + INTERVAL '30 days' ELSE expires_at END,claimed_at=CASE WHEN ?='READY' THEN COALESCE(claimed_at,NOW()) ELSE claimed_at END,last_error=?,updated_at=NOW() WHERE pairing_id=?",
                status, status, status, truncate(request.errorMessage(), 500), pairingId);
        return mapAssistantPairing(assistantPairingByToken(pairingId, request.pairingToken()), listAccountById(String.valueOf(accountId), tenantId));
    }

    public List<DeliveryView> listAssistantDeliveries(String pairingId, String token) {
        Map<String, Object> pairing = assistantPairingByToken(pairingId, token);
        assertPairingActive(pairing);
        Long accountId = ((Number) pairing.get("account_id")).longValue();
        Long tenantId = ((Number) pairing.get("tenant_id")).longValue();
        return jdbc.query("""
                SELECT d.*, a.account_name FROM omnichannel_publish_delivery d
                JOIN omnichannel_account a ON a.id=d.account_id
                WHERE d.account_id=? AND d.tenant_id=? AND d.status IN
                  ('ASSISTED_READY','ASSISTANT_PREPARING','AWAITING_CONFIRMATION','RUNNING')
                ORDER BY d.created_at DESC LIMIT 20
                """, this::mapDelivery, accountId, tenantId);
    }

    public void updateAssistantDeliveryStatus(String pairingId, String deliveryId, AssistantDeliveryStatusRequest request) {
        Map<String, Object> pairing = assistantPairingByToken(pairingId, request.pairingToken());
        assertPairingActive(pairing);
        Long accountId = ((Number) pairing.get("account_id")).longValue();
        Long tenantId = ((Number) pairing.get("tenant_id")).longValue();
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ASSISTANT_PREPARING", "AWAITING_CONFIRMATION", "FAILED").contains(status)) {
            throw new BizException("无效的发布助手任务状态");
        }
        Long delivery = Long.valueOf(deliveryId.trim());
        int updated = jdbc.update("""
                UPDATE omnichannel_publish_delivery SET status=?,
                    error_code=CASE WHEN ?='FAILED' THEN 'ASSISTANT_FAILED' ELSE NULL END,
                    error_message=?,updated_at=NOW()
                WHERE id=? AND account_id=? AND tenant_id=? AND status IN
                  ('ASSISTED_READY','ASSISTANT_PREPARING','AWAITING_CONFIRMATION')
                """, status, status, truncate(request.errorMessage(), 1000), delivery, accountId, tenantId);
        if (updated == 0) throw new BizException("发布任务不存在或状态已变化");
        Long jobId = jdbc.queryForObject("SELECT job_id FROM omnichannel_publish_delivery WHERE id=? AND account_id=? AND tenant_id=?",
                Long.class, delivery, accountId, tenantId);
        recalculate(jobId, tenantId);
    }

    public void assistantConfirmDelivery(String pairingId, String token, String deliveryId, String publishUrl) {
        Map<String, Object> pairing = assistantPairingByToken(pairingId, token);
        assertPairingActive(pairing);
        if (!StringUtils.hasText(publishUrl) || !publishUrl.startsWith("https://")) {
            throw new BizException("请填写已发布内容的 https 链接");
        }
        Long accountId = ((Number) pairing.get("account_id")).longValue();
        Long tenantId = ((Number) pairing.get("tenant_id")).longValue();
        Long delivery = Long.valueOf(deliveryId.trim());
        int updated = jdbc.update("""
                UPDATE omnichannel_publish_delivery SET status='SUCCEEDED',publish_url=?,confirmed_at=NOW(),
                    error_code=NULL,error_message=NULL,updated_at=NOW()
                WHERE id=? AND account_id=? AND tenant_id=? AND status IN ('ASSISTED_READY','AWAITING_CONFIRMATION')
                """, publishUrl.trim(), delivery, accountId, tenantId);
        if (updated == 0) throw new BizException("发布任务不存在或已确认");
        Long jobId = jdbc.queryForObject("SELECT job_id FROM omnichannel_publish_delivery WHERE id=? AND account_id=? AND tenant_id=?", Long.class, delivery, accountId, tenantId);
        recalculate(jobId, tenantId);
    }

    public OAuthStartResponse startOAuth(String platform) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        String code = normalizePlatform(platform);
        rejectLegacyPlatform(code);
        Map<String, Object> config = platformRow(code);
        if (!Boolean.TRUE.equals(config.get("enabled"))) throw new BizException("该平台暂未启用");
        if (!"DIRECT".equalsIgnoreCase(String.valueOf(config.get("capability")))) {
            throw new BizException("该平台当前采用辅助发布，无需 OAuth 授权");
        }
        requireText(config.get("auth_url"), "平台尚未配置官方授权地址");
        requireText(config.get("client_id"), "平台尚未配置 App ID / Client Key");
        requireText(config.get("client_secret"), "平台尚未配置 App Secret");
        String state = randomToken();
        OffsetDateTime expires = OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10);
        String redirect = frontendBaseUrl + "/publish";
        jdbc.update("INSERT INTO omnichannel_oauth_state(state_hash,tenant_id,user_id,platform,account_name,redirect_uri,expires_at) VALUES(?,?,?,?,?,?,?)",
                hash(state), tenantId, userId, code, code + " 账号", callbackUrl(code), expires);
        String auth = UriComponentsBuilder.fromUriString(String.valueOf(config.get("auth_url")))
                .queryParam(String.valueOf(config.get("client_id_param")), config.get("client_id"))
                .queryParam("response_type", "code")
                .queryParam("scope", config.get("scopes"))
                .queryParam("redirect_uri", callbackUrl(code))
                .queryParam("state", state).build().encode().toUriString();
        return new OAuthStartResponse(code, auth, expires);
    }

    public String handleOAuthCallback(String platform, String code, String state, String error) {
        String normalized = normalizePlatform(platform);
        if (StringUtils.hasText(error)) return redirectResult(normalized, false, error);
        if (!StringUtils.hasText(code) || !StringUtils.hasText(state)) return redirectResult(normalized, false, "授权参数缺失");
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT * FROM omnichannel_oauth_state WHERE state_hash=? AND platform=?
                    AND consumed_at IS NULL AND expires_at > NOW()
                """, hash(state), normalized);
        if (rows.isEmpty()) return redirectResult(normalized, false, "授权已过期，请重新授权");
        // Consume the state before exchanging the code.  OAuth callbacks can
        // be retried by browsers/proxies; an atomic compare-and-set prevents
        // the same authorization code from creating duplicate accounts.
        int consumed = jdbc.update("""
                UPDATE omnichannel_oauth_state SET consumed_at=NOW()
                WHERE state_hash=? AND platform=? AND consumed_at IS NULL AND expires_at > NOW()
                """, hash(state), normalized);
        if (consumed == 0) return redirectResult(normalized, false, "授权已使用，请重新授权");
        Map<String, Object> oauth = rows.get(0);
        try {
            Map<String, Object> config = platformRow(normalized);
            JsonNode token = exchangeToken(config, code);
            String access = nodeText(token, String.valueOf(config.get("access_token_path")));
            if (!StringUtils.hasText(access)) throw new BizException("平台未返回 access token");
            String refresh = nodeText(token, String.valueOf(config.get("refresh_token_path")));
            String openId = nodeText(token, String.valueOf(config.get("open_id_path")));
            long expiresIn = nodeLong(token, String.valueOf(config.get("expires_in_path")), 7 * 24 * 3600L);
            Long tenantId = ((Number) oauth.get("tenant_id")).longValue();
            Long userId = ((Number) oauth.get("user_id")).longValue();
            String accountName = StringUtils.hasText(openId) ? normalized + " · " + openId : normalized + " 账号";
            int accountCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM omnichannel_account WHERE tenant_id=? AND platform=? AND deleted=0",
                    Integer.class, tenantId, normalized);
            int maxAccounts = ((Number) config.get("max_accounts_per_tenant")).intValue();
            int existing = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM omnichannel_account WHERE tenant_id=? AND platform=? AND account_name=? AND deleted=0",
                    Integer.class, tenantId, normalized, accountName);
            if (accountCount >= maxAccounts && existing == 0) {
                throw new BizException("该平台账号已达到企业上限（" + maxAccounts + " 个）");
            }
            jdbc.update("""
                    INSERT INTO omnichannel_account(id,tenant_id,platform,account_name,external_account_id,access_token,refresh_token,expires_at,authorization_mode,auth_status,created_by)
                    VALUES(?,?,?,?,?,?,?,?, 'OAUTH','READY',?)
                    ON CONFLICT (tenant_id, platform, account_name) WHERE deleted=0 DO UPDATE SET
                      external_account_id=EXCLUDED.external_account_id, access_token=EXCLUDED.access_token,
                      refresh_token=COALESCE(EXCLUDED.refresh_token,omnichannel_account.refresh_token),
                      expires_at=EXCLUDED.expires_at, auth_status='READY', last_error=NULL, updated_at=NOW()
                    """, IdWorker.getId(), tenantId, normalized, accountName, openId,
                    encryption.encrypt(access), StringUtils.hasText(refresh) ? encryption.encrypt(refresh) : null,
                    OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(expiresIn), userId);
            return redirectResult(normalized, true, null);
        } catch (Exception ex) {
            return redirectResult(normalized, false, ex.getMessage() == null ? "授权失败" : ex.getMessage());
        }
    }

    public DouyinQrSessionResponse createDouyinQrSession() {
        throw new BizException("旧版网页扫码授权已停用，请使用个人号发布助手配对");
    }

    public DouyinQrSessionInfoResponse getDouyinQrSessionInfo(String sessionId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT * FROM omnichannel_oauth_state WHERE state_hash=? AND platform='DOUYIN'
                """, hash(sessionId));
        if (rows.isEmpty()) {
            return new DouyinQrSessionInfoResponse(sessionId, "DOUYIN", "EXPIRED", false, null);
        }
        Map<String, Object> state = rows.get(0);
        OffsetDateTime expires = toOffsetDateTime(state.get("expires_at"));
        if (expires != null && expires.isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            return new DouyinQrSessionInfoResponse(sessionId, "DOUYIN", "EXPIRED", false, expires);
        }
        if (state.get("consumed_at") != null) {
            return new DouyinQrSessionInfoResponse(sessionId, "DOUYIN", "CONFIRMED", false, expires);
        }
        return new DouyinQrSessionInfoResponse(sessionId, "DOUYIN", "WAITING", true, expires);
    }

    public AccountView confirmDouyinQrAuthFromMobile(DouyinQrConfirmRequest request) {
        throw new BizException("不能在网页中模拟平台授权，请使用本机发布助手完成官方登录");
    }

    public DouyinQrStatusResponse getDouyinQrStatus(String sessionId) {
        Long tenantId = tenantGuard.requireTenantId();
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT * FROM omnichannel_oauth_state WHERE state_hash=? AND platform='DOUYIN' AND tenant_id=?
                """, hash(sessionId), tenantId);
        if (rows.isEmpty()) {
            return new DouyinQrStatusResponse(sessionId, "EXPIRED", null, null, null);
        }
        Map<String, Object> state = rows.get(0);
        OffsetDateTime expires = toOffsetDateTime(state.get("expires_at"));
        if (expires != null && expires.isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            return new DouyinQrStatusResponse(sessionId, "EXPIRED", null, null, null);
        }
        Object consumed = state.get("consumed_at");
        if (consumed != null) {
            String accountName = (String) state.get("account_name");
            List<AccountView> accounts = listAccounts().stream()
                    .filter(a -> "DOUYIN".equals(a.platform()) && Objects.equals(a.accountName(), accountName))
                    .toList();
            AccountView acc = accounts.isEmpty() ? null : accounts.get(0);
            return new DouyinQrStatusResponse(sessionId, "CONFIRMED", accountName, null, acc);
        }
        return new DouyinQrStatusResponse(sessionId, "WAITING", null, null, null);
    }

    public AccountView confirmDouyinQrAuth(DouyinQrConfirmRequest request) {
        throw new BizException("不能在网页中模拟平台授权，请使用本机发布助手完成官方登录");
    }

    public void checkAccount(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long accountId = Long.valueOf(id.trim());
        Map<String, Object> account = accountRow(id, tenantId);
        String platform = String.valueOf(account.get("platform"));
        String mode = String.valueOf(account.get("authorization_mode"));
        try {
            if ("LOCAL_ASSISTED".equalsIgnoreCase(mode)) {
                if (!"READY".equalsIgnoreCase(String.valueOf(account.get("auth_status")))) {
                    throw new BizException(401, "发布助手尚未完成官方登录，请先连接并登录该平台");
                }
                OffsetDateTime expires = toOffsetDateTime(account.get("expires_at"));
                if (expires != null && expires.isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
                    throw new BizException(401, "本机平台会话已过期，请在发布助手中重新登录");
                }
                jdbc.update("UPDATE omnichannel_account SET last_checked_at=NOW(),last_error=NULL,updated_at=NOW() WHERE id=? AND tenant_id=?", accountId, tenantId);
                return;
            }
            if ("DOUYIN".equals(platform) && "OAUTH".equals(mode)) {
                Map<String, Object> config = platformRow(platform);
                String token = encryption.decrypt((String) account.get("access_token"));
                String openId = (String) account.get("external_account_id");
                String url = UriComponentsBuilder.fromUriString(String.valueOf(config.get("api_base_url")) + "/oauth/userinfo/")
                        .queryParam("access_token", token)
                        .queryParam("open_id", openId)
                        .build().encode().toUriString();
                ResponseEntity<JsonNode> response = restTemplate.exchange(url, HttpMethod.GET,
                        new HttpEntity<>(headers("access-token", token)), JsonNode.class);
                if (!isApiSuccess(response.getBody())) throw new BizException(apiError(response.getBody(), "平台校验失败"));
            }
            jdbc.update("UPDATE omnichannel_account SET auth_status='READY',last_checked_at=NOW(),last_error=NULL,updated_at=NOW() WHERE id=? AND tenant_id=?", accountId, tenantId);
        } catch (Exception ex) {
            jdbc.update("UPDATE omnichannel_account SET auth_status='ERROR',last_checked_at=NOW(),last_error=?,updated_at=NOW() WHERE id=? AND tenant_id=?",
                    truncate(ex.getMessage(), 500), accountId, tenantId);
            throw new BizException("账号连通性校验失败：" + truncate(ex.getMessage(), 180));
        }
    }

    @Transactional
    public JobView createJob(PublishRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        if (!Boolean.TRUE.equals(request.riskConfirmed())) throw new BizException("请先确认平台内容规范与 AI 生成内容风险提示");
        Map<String, Object> article = articleRow(request.articleId(), tenantId);
        List<Long> ids = request.accountIds().stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) throw new BizException("请至少选择一个已授权或已绑定的平台账号");
        OffsetDateTime schedule = request.scheduleAt() == null ? OffsetDateTime.now(ZoneOffset.UTC) : request.scheduleAt();
        List<Map<String, Object>> accounts = new ArrayList<>();
        for (Long id : ids) {
            Map<String, Object> account = accountRow(String.valueOf(id), tenantId);
            if (!"READY".equalsIgnoreCase(String.valueOf(account.get("auth_status")))) {
                throw new BizException("账号【" + account.get("account_name") + "】尚未完成官方登录，请先连接发布助手");
            }
            accounts.add(account);
        }
        Long jobId = IdWorker.getId();
        jdbc.update("""
                INSERT INTO omnichannel_publish_job(id,tenant_id,article_id,title,content_snapshot,schedule_at,status,risk_confirmed,created_by)
                VALUES(?,?,?,?,?,?,'SCHEDULED',TRUE,?)
                """, jobId, tenantId, request.articleId(), article.get("title"), article.get("content"), schedule, userId);
        for (Map<String, Object> account : accounts) {
            Long deliveryId = IdWorker.getId();
            String platform = String.valueOf(account.get("platform"));
            Map<String, Object> config = platformRow(platform);
            String capability = String.valueOf(config.get("capability"));
            String mode = String.valueOf(account.get("authorization_mode"));
            boolean direct = "DIRECT".equalsIgnoreCase(capability);
            String initialStatus = direct ? "PENDING" : "ASSISTED_READY";
            String assistJson = mapper.valueToTree(assistedPayload(article, platform, tenantId)).toString();
            jdbc.update("""
                    INSERT INTO omnichannel_publish_delivery(id,job_id,tenant_id,account_id,platform,status,assist_payload)
                    VALUES(?,?,?,?,?,?,?::jsonb)
                    """, deliveryId, jobId, tenantId, account.get("id"), platform, initialStatus, assistJson);
        }
        recalculate(jobId, tenantId);
        if (!schedule.isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            runAfterCommit(jobId, tenantId, userId);
        }
        return getJob(String.valueOf(jobId));
    }

    public List<JobView> listJobs() {
        Long tenantId = tenantGuard.requireTenantId();
        List<String> ids = jdbc.query("SELECT id FROM omnichannel_publish_job WHERE tenant_id=? ORDER BY created_at DESC LIMIT 50",
                (rs, row) -> String.valueOf(rs.getLong("id")), tenantId);
        return ids.stream().map(this::getJob).toList();
    }

    public JobView getJob(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long jobId = Long.valueOf(id.trim());
        Map<String, Object> job = jobRow(id, tenantId);
        List<DeliveryView> deliveries = jdbc.query("""
                SELECT d.*, a.account_name FROM omnichannel_publish_delivery d JOIN omnichannel_account a ON a.id=d.account_id
                WHERE d.job_id=? AND d.tenant_id=? ORDER BY d.created_at
                """, (rs, row) -> new DeliveryView(String.valueOf(rs.getLong("id")), String.valueOf(rs.getLong("account_id")),
                rs.getString("platform"), rs.getString("account_name"), rs.getString("status"), rs.getString("publish_url"),
                rs.getString("external_id"), jsonMap(rs.getString("assist_payload")), rs.getString("error_code"),
                rs.getString("error_message"), rs.getInt("attempts"), rs.getObject("next_retry_at", OffsetDateTime.class),
                rs.getObject("confirmed_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class)),
                jobId, tenantId);
        return new JobView(String.valueOf(job.get("id")), String.valueOf(job.get("article_id")), String.valueOf(job.get("title")),
                toOffsetDateTime(job.get("schedule_at")), String.valueOf(job.get("status")), Boolean.TRUE.equals(job.get("risk_confirmed")),
                ((Number) job.get("success_count")).intValue(), ((Number) job.get("failed_count")).intValue(),
                ((Number) job.get("assisted_count")).intValue(), toOffsetDateTime(job.get("started_at")),
                toOffsetDateTime(job.get("finished_at")), toOffsetDateTime(job.get("created_at")), deliveries);
    }

    public JobView retry(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long jobId = Long.valueOf(id.trim());
        Map<String, Object> job = jobRow(id, tenantId);
        jdbc.update("UPDATE omnichannel_publish_delivery SET status='PENDING',next_retry_at=NULL,error_code=NULL,error_message=NULL,updated_at=NOW() WHERE job_id=? AND tenant_id=? AND status='FAILED'", jobId, tenantId);
        jdbc.update("UPDATE omnichannel_publish_job SET status='SCHEDULED',schedule_at=NOW(),finished_at=NULL,updated_at=NOW() WHERE id=? AND tenant_id=?", jobId, tenantId);
        runAsync(jobId, tenantId, ((Number) job.get("created_by")).longValue());
        return getJob(id);
    }

    public JobView confirmDelivery(String id, String publishUrl) {
        Long tenantId = tenantGuard.requireTenantId();
        Long deliveryId = Long.valueOf(id.trim());
        if (!StringUtils.hasText(publishUrl) || !publishUrl.startsWith("https://")) throw new BizException("请填写已发布内容的 https 链接");
        int updated = jdbc.update("UPDATE omnichannel_publish_delivery SET status='SUCCEEDED',publish_url=?,confirmed_at=NOW(),error_code=NULL,error_message=NULL,updated_at=NOW() WHERE id=? AND tenant_id=? AND status IN ('ASSISTED_READY','AWAITING_CONFIRMATION')", publishUrl.trim(), deliveryId, tenantId);
        if (updated == 0) throw new BizException("辅助发布记录不存在或已确认");
        Long jobId = jdbc.queryForObject("SELECT job_id FROM omnichannel_publish_delivery WHERE id=? AND tenant_id=?", Long.class, deliveryId, tenantId);
        recalculate(jobId, tenantId);
        return getJob(String.valueOf(jobId));
    }

    public void executeDueJobs() {
        List<Long> ids = jdbc.query("""
                SELECT id FROM omnichannel_publish_job WHERE status='SCHEDULED' AND schedule_at<=NOW()
                UNION SELECT DISTINCT j.id FROM omnichannel_publish_job j JOIN omnichannel_publish_delivery d ON d.job_id=j.id
                WHERE j.status='PARTIAL' AND d.status='FAILED' AND d.next_retry_at<=NOW()
                ORDER BY id LIMIT 20
                """, (rs, row) -> rs.getLong(1));
        for (Long id : ids) {
            Map<String, Object> job = jdbc.queryForMap("SELECT tenant_id,created_by FROM omnichannel_publish_job WHERE id=?", id);
            runAsync(id, ((Number) job.get("tenant_id")).longValue(), ((Number) job.get("created_by")).longValue());
        }
    }

    private void runAsync(Long jobId, Long tenantId, Long userId) {
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            UserContext.setTenantId(tenantId); UserContext.setUserId(userId);
            try { executeJob(jobId, tenantId); } finally { UserContext.clear(); }
        });
    }

    /** Start an immediate job only after its transaction is visible to workers. */
    private void runAfterCommit(Long jobId, Long tenantId, Long userId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            runAsync(jobId, tenantId, userId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                runAsync(jobId, tenantId, userId);
            }
        });
    }

    public void executeJob(Long jobId, Long tenantId) {
        if (jdbc.update("UPDATE omnichannel_publish_job SET status='RUNNING',started_at=COALESCE(started_at,NOW()),updated_at=NOW() WHERE id=? AND tenant_id=? AND status IN ('SCHEDULED','PARTIAL','RUNNING')", jobId, tenantId) == 0) return;
        Map<String, Object> job = jobRow(String.valueOf(jobId), tenantId);
        List<Long> deliveries = jdbc.query("SELECT id FROM omnichannel_publish_delivery WHERE job_id=? AND tenant_id=? AND status IN ('PENDING','FAILED') AND (next_retry_at IS NULL OR next_retry_at<=NOW())", (rs, row) -> rs.getLong(1), jobId, tenantId);
        for (Long deliveryId : deliveries) dispatch(job, deliveryId, tenantId);
        recalculate(jobId, tenantId);
    }

    private void dispatch(Map<String, Object> job, Long deliveryId, Long tenantId) {
        Map<String, Object> delivery = jdbc.queryForMap("SELECT d.*,a.*,p.* FROM omnichannel_publish_delivery d JOIN omnichannel_account a ON a.id=d.account_id JOIN omnichannel_platform_config p ON p.platform=d.platform WHERE d.id=? AND d.tenant_id=?", deliveryId, tenantId);
        String platform = String.valueOf(delivery.get("platform"));
        try {
            String capability = String.valueOf(delivery.get("capability"));
            boolean direct = "DIRECT".equalsIgnoreCase(capability);
            if (direct) {
                if (!"DOUYIN".equals(platform)) {
                    throw new BizException("该平台尚未接入官方直发适配器，请在官方创作者中心确认发布");
                }
                if (!"READY".equals(String.valueOf(delivery.get("auth_status")))) throw new BizException(401, "账号尚未完成授权");
                DirectPublishResult result = publishDouyin(job, delivery, tenantId);
                jdbc.update("UPDATE omnichannel_publish_delivery SET status='SUCCEEDED',publish_url=?,external_id=?,attempts=attempts+1,error_code=NULL,error_message=NULL,updated_at=NOW() WHERE id=? AND tenant_id=?", result.publishUrl(), result.externalId(), deliveryId, tenantId);
            } else {
                Map<String, Object> payload = assistedPayload(job, platform, tenantId);
                jdbc.update("UPDATE omnichannel_publish_delivery SET status='ASSISTED_READY',assist_payload=?::jsonb,publish_url=?,attempts=attempts+1,error_code=NULL,error_message=NULL,updated_at=NOW() WHERE id=? AND tenant_id=?", mapper.writeValueAsString(payload), assistedUrl(platform), deliveryId, tenantId);
            }
        } catch (Exception ex) {
            int attempts = ((Number) delivery.getOrDefault("attempts", 0)).intValue() + 1;
            String message = truncate(ex.getMessage() == null ? "平台发布失败" : ex.getMessage(), 1000);
            String code = ex instanceof BizException && ((BizException) ex).getCode() == 401 ? "AUTH_REQUIRED" : "PUBLISH_FAILED";
            String status = "AUTH_REQUIRED".equals(code) ? "AUTH_REQUIRED" : "FAILED";
            OffsetDateTime retry = "AUTH_REQUIRED".equals(code) ? null : OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(Math.min(3600, 30L * (1L << Math.min(attempts, 6))));
            jdbc.update("UPDATE omnichannel_publish_delivery SET status=?,attempts=?,error_code=?,error_message=?,next_retry_at=?,updated_at=NOW() WHERE id=? AND tenant_id=?", status, attempts, code, message, retry, deliveryId, tenantId);
        }
    }

    private DirectPublishResult publishDouyin(Map<String, Object> job, Map<String, Object> account, Long tenantId) throws IOException {
        String authMode = String.valueOf(account.get("authorization_mode"));
        String accountName = String.valueOf(account.get("account_name"));

        if ("QR_SCAN".equalsIgnoreCase(authMode)) {
            throw new BizException(401, "旧版扫码托管凭据已失效，请重新使用发布助手绑定个人号");
        }
        if (account.get("access_token") == null) {
            throw new BizException(401, "抖音官方授权凭据缺失，请重新授权");
        }

        String token = encryption.decrypt((String) account.get("access_token"));
        OffsetDateTime expires = (OffsetDateTime) account.get("expires_at");
        if (expires == null || expires.isBefore(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(1))) {
            token = refreshDouyin(account, token, account.get("refresh_token"));
        }
        List<Map<String, Object>> images = jdbc.queryForList("SELECT file_id,image_url,alt_text FROM article_image_task WHERE tenant_id=? AND article_id=? AND status='SUCCEEDED' AND deleted=0 AND file_id IS NOT NULL ORDER BY use_type='COVER' DESC,created_at LIMIT 30", tenantId, job.get("article_id"));
        if (images.isEmpty()) {
            throw new BizException("文章尚未生成可发布图片，请先完成图文生成");
        }
        Map<String, Object> config = platformRow("DOUYIN");
        String openId = String.valueOf(account.get("external_account_id"));
        if (!StringUtils.hasText(openId) || "null".equalsIgnoreCase(openId)) {
            throw new BizException(401, "抖音账号缺少 open_id，请重新授权");
        }
        List<String> imageIds = new ArrayList<>();
        for (Map<String, Object> image : images) imageIds.add(uploadDouyinImage(String.valueOf(config.get("api_base_url")), token, openId, String.valueOf(image.get("file_id"))));
        String text = truncate(stripMarkdown(String.valueOf(job.get("title")) + "\n\n" + String.valueOf(job.get("content_snapshot"))), 1000);
        Map<String, Object> body = new LinkedHashMap<>(); body.put("text", text); body.put("image_list", imageIds);
        String url = UriComponentsBuilder.fromUriString(String.valueOf(config.get("api_base_url")) + "/api/douyin/v1/video/create_image_text/")
                .queryParam("open_id", openId).build().encode().toUriString();
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(url, new HttpEntity<>(body, headers("access-token", token)), JsonNode.class);
        JsonNode result = response.getBody();
        if (!isApiSuccess(result)) throw new BizException(apiError(result, "抖音发布失败"));
        String itemId = firstNodeText(result, "data.item_id", "data.aweme_id", "data.video_id");
        if (!StringUtils.hasText(itemId)) throw new BizException("抖音接口未返回作品 ID，暂不确认发布成功");
        return new DirectPublishResult("https://www.douyin.com/video/" + itemId, itemId);
    }

    private String uploadDouyinImage(String base, String token, String openId, String fileId) throws IOException {
        FileService.DownloadFile file = fileService.getDownloadFileById(fileId);
        byte[] bytes = Files.readAllBytes(file.path());
        if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) throw new BizException("图片大小必须在 1B–20MB 之间");
        ByteArrayResource resource = new ByteArrayResource(bytes) { @Override public String getFilename() { return file.fileName(); } };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>(); body.add("image", resource);
        HttpHeaders headers = headers("access-token", token); headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        String url = UriComponentsBuilder.fromUriString(base + "/api/douyin/v1/video/upload_image/")
                .queryParam("open_id", openId).build().encode().toUriString();
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(url, new HttpEntity<>(body, headers), JsonNode.class);
        JsonNode result = response.getBody(); if (!isApiSuccess(result)) throw new BizException(apiError(result, "抖音图片上传失败"));
        String imageId = firstNodeText(result, "data.image_id", "data.image.image_id");
        if (!StringUtils.hasText(imageId)) throw new BizException("抖音未返回图片 ID");
        return imageId;
    }

    private String refreshDouyin(Map<String, Object> account, String oldToken, Object encryptedRefresh) {
        if (encryptedRefresh == null || !StringUtils.hasText(String.valueOf(encryptedRefresh))) throw new BizException(401, "抖音授权已过期，请重新授权");
        Map<String, Object> config = platformRow("DOUYIN");
        String refresh = encryption.decrypt(String.valueOf(encryptedRefresh));
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>(); form.add("grant_type", "refresh_token");
        form.add(String.valueOf(config.get("client_id_param")), String.valueOf(config.get("client_id"))); form.add("refresh_token", refresh);
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(String.valueOf(config.get("api_base_url")) + "/oauth/refresh_token/", new HttpEntity<>(form, formHeaders()), JsonNode.class);
        JsonNode node = response.getBody(); String access = firstNodeText(node, "data.access_token", "access_token");
        if (!StringUtils.hasText(access)) throw new BizException(401, "抖音授权已过期，请重新授权");
        String newRefresh = firstNodeText(node, "data.refresh_token", "refresh_token"); long expires = nodeLong(node, "data.expires_in", 7 * 24 * 3600L);
        jdbc.update("UPDATE omnichannel_account SET access_token=?,refresh_token=COALESCE(?,refresh_token),expires_at=?,auth_status='READY',updated_at=NOW() WHERE id=?", encryption.encrypt(access), StringUtils.hasText(newRefresh) ? encryption.encrypt(newRefresh) : null, OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(expires), account.get("id"));
        return access;
    }

    private JsonNode exchangeToken(Map<String, Object> config, String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>(); form.add("grant_type", "authorization_code");
        form.add(String.valueOf(config.get("client_id_param")), String.valueOf(config.get("client_id")));
        form.add(String.valueOf(config.get("client_secret_param")), encryption.decrypt(String.valueOf(config.get("client_secret"))));
        form.add(String.valueOf(config.get("code_param")), code);
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(String.valueOf(config.get("token_url")), new HttpEntity<>(form, formHeaders()), JsonNode.class);
        if (!isApiSuccess(response.getBody())) throw new BizException(apiError(response.getBody(), "平台授权失败"));
        return response.getBody();
    }

    private Map<String, Object> assistedPayload(Map<String, Object> source, String platform, Long tenantId) {
        Object articleId = source.get("article_id") != null ? source.get("article_id") : source.get("id");
        List<Map<String, Object>> images = Collections.emptyList();
        if (articleId != null) {
            try {
                images = jdbc.queryForList("SELECT image_url,alt_text FROM article_image_task WHERE tenant_id=? AND article_id=? AND status='SUCCEEDED' AND deleted=0 AND image_url IS NOT NULL ORDER BY use_type='COVER' DESC,created_at LIMIT 30", tenantId, Long.valueOf(String.valueOf(articleId)));
            } catch (Exception ignored) {
            }
        }
        String title = source.get("title") != null ? String.valueOf(source.get("title")) : "";
        String content = source.get("content_snapshot") != null ? String.valueOf(source.get("content_snapshot")) : (source.get("content") != null ? String.valueOf(source.get("content")) : "");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("platform", platform);
        res.put("title", title);
        res.put("content", content);
        res.put("images", images != null ? images : Collections.emptyList());
        res.put("steps", List.of("复制标题、正文和图片", "打开平台创作者中心", "粘贴内容并检查平台规范", "完成发布后回填公开链接"));
        return res;
    }

    private void recalculate(Long jobId, Long tenantId) {
        Map<String, Object> counts = jdbc.queryForMap("SELECT COUNT(*) FILTER(WHERE status='SUCCEEDED') success_count,COUNT(*) FILTER(WHERE status IN ('FAILED','AUTH_REQUIRED')) failed_count,COUNT(*) FILTER(WHERE status IN ('ASSISTED_READY','ASSISTANT_PREPARING','AWAITING_CONFIRMATION')) assisted_count,COUNT(*) total FROM omnichannel_publish_delivery WHERE job_id=? AND tenant_id=?", jobId, tenantId);
        int success = ((Number) counts.get("success_count")).intValue(), failed = ((Number) counts.get("failed_count")).intValue(), assisted = ((Number) counts.get("assisted_count")).intValue(), total = ((Number) counts.get("total")).intValue();
        String status = success + assisted + failed < total ? "RUNNING" : failed > 0 ? (success + assisted > 0 ? "PARTIAL" : "FAILED") : assisted > 0 ? (success > 0 ? "PARTIAL" : "AWAITING_CONFIRMATION") : "SUCCEEDED";
        jdbc.update("UPDATE omnichannel_publish_job SET status=?,success_count=?,failed_count=?,assisted_count=?,finished_at=CASE WHEN ? IN ('RUNNING','SCHEDULED') THEN NULL ELSE NOW() END,updated_at=NOW() WHERE id=? AND tenant_id=?", status, success, failed, assisted, status, jobId, tenantId);
    }

    private Map<String, Object> assistantPairingRow(String pairingId, Long tenantId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM omnichannel_assistant_pairing WHERE pairing_id=? AND tenant_id=?", pairingId, tenantId);
        if (rows.isEmpty()) throw new BizException("发布助手配对不存在或无权访问");
        Map<String, Object> row = rows.get(0);
        OffsetDateTime expires = toOffsetDateTime(row.get("expires_at"));
        if (expires != null && expires.isBefore(OffsetDateTime.now(ZoneOffset.UTC))
                && !"READY".equalsIgnoreCase(String.valueOf(row.get("status")))) {
            jdbc.update("UPDATE omnichannel_assistant_pairing SET status='EXPIRED',updated_at=NOW() WHERE pairing_id=? AND status='WAITING'", pairingId);
            row.put("status", "EXPIRED");
        }
        return row;
    }

    private Map<String, Object> assistantPairingByToken(String pairingId, String token) {
        if (!StringUtils.hasText(pairingId) || !StringUtils.hasText(token)) {
            throw new BizException("发布助手配对凭据缺失");
        }
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM omnichannel_assistant_pairing WHERE pairing_id=? AND pairing_token_hash=?",
                pairingId, hash(token.trim()));
        if (rows.isEmpty()) throw new BizException("发布助手配对凭据无效");
        return rows.get(0);
    }

    private AccountView listAccountById(String accountId, Long tenantId) {
        List<AccountView> accounts = jdbc.query("""
                SELECT a.*, p.display_name FROM omnichannel_account a
                JOIN omnichannel_platform_config p ON p.platform=a.platform
                WHERE a.id=? AND a.tenant_id=? AND a.deleted=0
                """, (rs, row) -> new AccountView(String.valueOf(rs.getLong("id")), rs.getString("platform"),
                rs.getString("display_name"), rs.getString("account_name"), rs.getString("external_account_id"),
                rs.getString("authorization_mode"), rs.getString("auth_status"),
                rs.getObject("expires_at", OffsetDateTime.class), rs.getObject("last_checked_at", OffsetDateTime.class),
                rs.getString("last_error"), rs.getObject("created_at", OffsetDateTime.class)),
                Long.valueOf(accountId), tenantId);
        return accounts.isEmpty() ? null : accounts.get(0);
    }

    private DeliveryView mapDelivery(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new DeliveryView(String.valueOf(rs.getLong("id")), String.valueOf(rs.getLong("account_id")),
                rs.getString("platform"), rs.getString("account_name"), rs.getString("status"), rs.getString("publish_url"),
                rs.getString("external_id"), jsonMap(rs.getString("assist_payload")), rs.getString("error_code"),
                rs.getString("error_message"), rs.getInt("attempts"), rs.getObject("next_retry_at", OffsetDateTime.class),
                rs.getObject("confirmed_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class));
    }

    private void assertPairingActive(Map<String, Object> pairing) {
        if ("EXPIRED".equalsIgnoreCase(String.valueOf(pairing.get("status")))) {
            throw new BizException("发布助手配对已失效，请重新生成");
        }
        OffsetDateTime expires = toOffsetDateTime(pairing.get("expires_at"));
        if (expires != null && expires.isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw new BizException("发布助手配对码已过期，请重新生成");
        }
    }

    private AssistantPairingStatusResponse mapAssistantPairing(Map<String, Object> pairing, AccountView account) {
        String platform = String.valueOf(pairing.get("platform"));
        Map<String, Object> config = platformRow(platform);
        return new AssistantPairingStatusResponse(
                String.valueOf(pairing.get("pairing_id")), platform, String.valueOf(config.get("display_name")),
                String.valueOf(pairing.get("status")), String.valueOf(pairing.get("official_url")),
                toOffsetDateTime(pairing.get("expires_at")),
                pairing.get("account_id") == null ? null : String.valueOf(pairing.get("account_id")), account,
                (String) pairing.get("last_error"));
    }

    private Map<String, Object> articleRow(Long id, Long tenant) { List<Map<String, Object>> rows = jdbc.queryForList("SELECT id,title,content FROM article WHERE id=? AND tenant_id=? AND deleted=0", id, tenant); if (rows.isEmpty()) throw new BizException("文章不存在或无权发布"); return rows.get(0); }
    private Map<String, Object> accountRow(String id, Long tenant) { Long accountId = Long.valueOf(id.trim()); List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM omnichannel_account WHERE id=? AND tenant_id=? AND deleted=0", accountId, tenant); if (rows.isEmpty()) throw new BizException("平台账号不存在或无权使用"); return rows.get(0); }
    private Map<String, Object> jobRow(String id, Long tenant) { Long jobId = Long.valueOf(id.trim()); List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM omnichannel_publish_job WHERE id=? AND tenant_id=?", jobId, tenant); if (rows.isEmpty()) throw new BizException("发布任务不存在"); return rows.get(0); }
    private Map<String, Object> platformRow(String platform) { List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM omnichannel_platform_config WHERE platform=?", platform); if (rows.isEmpty()) throw new BizException("平台配置不存在"); return rows.get(0); }
    private PlatformConfigView mapPlatform(java.sql.ResultSet rs, int row) throws java.sql.SQLException { String secret=rs.getString("client_secret"); return new PlatformConfigView(rs.getString("platform"),rs.getString("display_name"),rs.getBoolean("enabled"),rs.getString("capability"),rs.getString("capability_note"),rs.getString("docs_url"),rs.getString("auth_url"),rs.getString("token_url"),rs.getString("api_base_url"),rs.getString("client_id"),StringUtils.hasText(secret),rs.getString("scopes"),rs.getString("client_id_param"),rs.getString("client_secret_param"),rs.getString("code_param"),rs.getString("access_token_path"),rs.getString("refresh_token_path"),rs.getString("open_id_path"),rs.getString("expires_in_path"),rs.getInt("max_accounts_per_tenant"),rs.getObject("updated_at",OffsetDateTime.class)); }
    private Map<String, Object> jsonMap(String json) { try { return StringUtils.hasText(json) ? mapper.readValue(json, Map.class) : Collections.emptyMap(); } catch (Exception e) { return Collections.emptyMap(); } }
    private String normalizePlatform(String value) { String p=StringUtils.hasText(value)?value.trim().toUpperCase():""; if(!PLATFORMS.contains(p)) throw new BizException("暂不支持该平台"); return p; }
    private void rejectLegacyPlatform(String platform) { if ("TOUTIAO".equals(platform)) throw new BizException("今日头条已下线，请选择快手"); }
    private String callbackUrl(String platform) { return backendBaseUrl + "/publishing/omnichannel/oauth/" + platform.toLowerCase() + "/callback"; }
    private String redirectResult(String platform, boolean success, String error) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(frontendBaseUrl + "/publish")
                .queryParam("oauth", success ? "success" : "error")
                .queryParam("platform", platform);
        if (StringUtils.hasText(error)) builder.queryParam("message", error);
        return builder.build().encode().toUriString();
    }
    private String assistedUrl(String platform) {
        return switch (platform) {
            case "DOUYIN" -> "https://creator.douyin.com/";
            case "XIAOHONGSHU" -> "https://creator.xiaohongshu.com/";
            case "KUAISHOU" -> "https://cp.kuaishou.com/";
            default -> throw new BizException("该平台暂不支持个人号辅助发布");
        };
    }
    private String randomToken() { byte[] bytes=new byte[32]; RANDOM.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private String hash(String value) { try { return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); } catch(Exception e) { throw new IllegalStateException(e); } }
    private HttpHeaders headers(String name,String value) { HttpHeaders h=new HttpHeaders(); h.set(name,value); h.setAccept(List.of(MediaType.APPLICATION_JSON)); return h; }
    private HttpHeaders formHeaders() { HttpHeaders h=new HttpHeaders(); h.setContentType(MediaType.APPLICATION_FORM_URLENCODED); h.setAccept(List.of(MediaType.APPLICATION_JSON)); return h; }
    private String nodeText(JsonNode root,String path) { if(root==null)return null; JsonNode n=root; for(String part:path.split("\\.")){ n=n.path(part); if(n.isMissingNode())return null; } return n.isValueNode()?n.asText():null; }
    private String firstNodeText(JsonNode root,String... paths){for(String p:paths){String s=nodeText(root,p);if(StringUtils.hasText(s))return s;}return null;}
    private long nodeLong(JsonNode root,String path,long fallback){String s=nodeText(root,path);try{return s==null?fallback:Long.parseLong(s);}catch(Exception e){return fallback;}}
    private boolean isApiSuccess(JsonNode node){
        if(node==null)return false;
        for(String path: List.of("code", "data.error_code", "extra.error_code")){
            JsonNode code=node;
            for(String part:path.split("\\.")){ code=code.path(part); }
            if(!code.isMissingNode() && !code.isNull()) return code.asInt(1)==0;
        }
        return true;
    }
    private String apiError(JsonNode node,String fallback){if(node==null)return fallback;String s=firstNodeText(node,"message","msg","data.description","data.error_description");return StringUtils.hasText(s)?s:fallback;}
    private String stripMarkdown(String s){return s.replaceAll("!\\[[^]]*\\]\\([^)]*\\)","").replaceAll("[#*_`>]","").replaceAll("\\s+"," ").trim();}
    private String truncate(String s,int max){if(s==null)return null;return s.length()<=max?s:s.substring(0,max);}
    private String text(String v,String fallback){return StringUtils.hasText(v)?v.trim():fallback;}
    private boolean bool(Boolean v,Boolean fallback){return v==null?Boolean.TRUE.equals(fallback):v;}
    private void requireText(Object v,String message){if(!StringUtils.hasText(String.valueOf(v))||"null".equals(String.valueOf(v)))throw new BizException(message);}
    private OffsetDateTime toOffsetDateTime(Object val) {
        if (val == null) return null;
        if (val instanceof OffsetDateTime odt) return odt;
        if (val instanceof java.sql.Timestamp ts) return ts.toInstant().atOffset(ZoneOffset.UTC);
        if (val instanceof java.time.LocalDateTime ldt) return ldt.atOffset(ZoneOffset.UTC);
        if (val instanceof java.util.Date d) return d.toInstant().atOffset(ZoneOffset.UTC);
        return null;
    }
}
