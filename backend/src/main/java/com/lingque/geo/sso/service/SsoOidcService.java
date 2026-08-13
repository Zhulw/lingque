package com.lingque.geo.sso.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.JwtService;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.sso.dto.SsoProviderInfo;
import com.lingque.geo.sso.entity.SsoConfigEntity;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * OIDC / OAuth2 授权码流（自建实现，不依赖 spring-security-oauth2-client）
 */
@Service
public class SsoOidcService {

  private static final Logger logger = LoggerFactory.getLogger(SsoOidcService.class);
  private static final long STATE_TTL_MS = 10 * 60 * 1000L;
  private static final long LOGIN_CODE_TTL_MS = 60 * 1000L;

  private final SsoConfigService ssoConfigService;
  private final SysUserMapper sysUserMapper;
  private final JwtService jwtService;
  private final PasswordEncoder passwordEncoder;
  private final ObjectMapper objectMapper;
  private final SecretEncryptionService secretEncryptionService;
  private final RestTemplate restTemplate;

  private final Map<String, StateEntry> stateStore = new ConcurrentHashMap<>();
  private final Map<String, LoginCodeEntry> loginCodeStore = new ConcurrentHashMap<>();

  @Value("${lingque.frontend-base-url:http://localhost:3000}")
  private String frontendBaseUrl;

  public SsoOidcService(SsoConfigService ssoConfigService,
                        SysUserMapper sysUserMapper,
                        JwtService jwtService,
                        PasswordEncoder passwordEncoder,
                        ObjectMapper objectMapper,
                        SecretEncryptionService secretEncryptionService,
                        RestTemplate restTemplate) {
    this.ssoConfigService = ssoConfigService;
    this.sysUserMapper = sysUserMapper;
    this.jwtService = jwtService;
    this.passwordEncoder = passwordEncoder;
    this.objectMapper = objectMapper;
    this.secretEncryptionService = secretEncryptionService;
    this.restTemplate = restTemplate;
  }

  /** 登录页公开展示的可用 SSO 提供方 */
  public List<SsoProviderInfo> availableProviders() {
    return ssoConfigService.list(
            new LambdaQueryWrapper<SsoConfigEntity>()
                .eq(SsoConfigEntity::getEnabled, 1))
        .stream()
        .map(cfg -> new SsoProviderInfo(
            cfg.providerName,
            cfg.providerType,
            "/api/v1/sso/login/" + cfg.id))
        .toList();
  }

  /** 构造跳转到 IdP 的授权地址 */
  public String buildAuthorizeUrl(Long providerId, String backendBase) {
    SsoConfigEntity config = ssoConfigService.requireEnabledById(providerId);
    String state = UUID.randomUUID().toString().replace("-", "");
    stateStore.put(state, new StateEntry(config.id, System.currentTimeMillis()));

    String redirectUri = backendBase + "/api/v1/sso/callback";
    String scopes = StringUtils.hasText(config.scopes) ? config.scopes : "openid profile email";

    return UriComponentsBuilder.fromUriString(config.authorizationUri)
        .queryParam("response_type", "code")
        .queryParam("client_id", config.clientId)
        .queryParam("redirect_uri", redirectUri)
        .queryParam("scope", scopes)
        .queryParam("state", state)
        .build()
        .encode(StandardCharsets.UTF_8)
        .toUriString();
  }

  /** 处理 IdP 回调：换 token -> 拉取用户信息 -> 登录/创建用户 -> 生成 JWT -> 返回前端落地地址 */
  public String handleCallback(String code, String state, String backendBase) {
    if (!StringUtils.hasText(code)) {
      throw new BizException("SSO 回调缺少授权码");
    }
    StateEntry entry = stateStore.remove(state);
    if (entry == null || System.currentTimeMillis() - entry.createdAt > STATE_TTL_MS) {
      throw new BizException("SSO 状态校验失败或已过期，请重新发起登录");
    }

    SsoConfigEntity config = ssoConfigService.requireById(entry.configId);
    String redirectUri = backendBase + "/api/v1/sso/callback";

    String accessToken = exchangeToken(config, code, redirectUri);
    Map<String, Object> userInfo = fetchUserInfo(config, accessToken);

    String username = resolveUsername(userInfo);
    SysUserEntity user = findByUsername(config.tenantId, username);
    if (user == null) {
      if (!(config.autoCreateUser != null && config.autoCreateUser == 1)) {
        throw new BizException("SSO 账号「" + username + "」未在本系统注册，且未开启自动创建，请联系管理员");
      }
      user = createUser(config.tenantId, username, userInfo);
    } else {
      if (!"ACTIVE".equalsIgnoreCase(user.status)) {
        throw new BizException("账号已被禁用，无法通过 SSO 登录");
      }
      user.lastLoginAt = OffsetDateTime.now();
      sysUserMapper.updateById(user);
    }

    String token = jwtService.generateToken(user.username, user.id, user.tenantId, user.role);
    String loginCode = UUID.randomUUID().toString().replace("-", "");
    loginCodeStore.put(loginCode, new LoginCodeEntry(token, user.username, System.currentTimeMillis()));
    return frontendBaseUrl + "/sso/callback?code=" + loginCode;
  }

  public SsoLoginResult exchangeLoginCode(String code) {
    if (!StringUtils.hasText(code)) {
      throw new BizException("SSO 登录码不能为空");
    }
    LoginCodeEntry entry = loginCodeStore.remove(code);
    if (entry == null || System.currentTimeMillis() - entry.createdAt > LOGIN_CODE_TTL_MS) {
      throw new BizException("SSO 登录码无效或已过期，请重新登录");
    }
    return new SsoLoginResult(entry.token, entry.username);
  }

  private String exchangeToken(SsoConfigEntity config, String code, String redirectUri) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
    headers.setBasicAuth(config.clientId,
        config.clientSecret == null ? "" : secretEncryptionService.decrypt(config.clientSecret));

    MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
    body.add("grant_type", "authorization_code");
    body.add("code", code);
    body.add("redirect_uri", redirectUri);
    body.add("client_id", config.clientId);

    HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);
    ResponseEntity<String> response = restTemplate.exchange(config.tokenUri, HttpMethod.POST, entity, String.class);
    if (!response.getStatusCode().is2xxSuccessful() || !StringUtils.hasText(response.getBody())) {
      throw new BizException("SSO 令牌交换失败（" + response.getStatusCode().value() + "）");
    }
    try {
      JsonNode node = objectMapper.readTree(response.getBody());
      JsonNode token = node.get("access_token");
      if (token == null || !StringUtils.hasText(token.asText())) {
        throw new BizException("SSO 令牌交换响应缺少 access_token");
      }
      return token.asText();
    } catch (Exception e) {
      if (e instanceof BizException biz) {
        throw biz;
      }
      throw new BizException("SSO 令牌交换响应解析失败");
    }
  }

  private Map<String, Object> fetchUserInfo(SsoConfigEntity config, String accessToken) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(accessToken);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    try {
      ResponseEntity<String> response = restTemplate.exchange(config.userinfoUri, HttpMethod.GET, entity, String.class);
      if (!response.getStatusCode().is2xxSuccessful() || !StringUtils.hasText(response.getBody())) {
        throw new BizException("SSO 用户信息拉取失败");
      }
      JsonNode node = objectMapper.readTree(response.getBody());
      Map<String, Object> info = objectMapper.convertValue(node, Map.class);
      logger.info("SSO userinfo keys: {}", info.keySet());
      return info;
    } catch (Exception e) {
      if (e instanceof BizException biz) {
        throw biz;
      }
      throw new BizException("SSO 用户信息解析失败");
    }
  }

  private String resolveUsername(Map<String, Object> userInfo) {
    if (StringUtils.hasText(objStr(userInfo.get("email")))) {
      return objStr(userInfo.get("email"));
    }
    if (StringUtils.hasText(objStr(userInfo.get("preferred_username")))) {
      return objStr(userInfo.get("preferred_username"));
    }
    if (StringUtils.hasText(objStr(userInfo.get("sub")))) {
      return "sso_" + objStr(userInfo.get("sub"));
    }
    throw new BizException("SSO 用户信息中无法识别用户标识（email/sub）");
  }

  private SysUserEntity findByUsername(Long tenantId, String username) {
    return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUserEntity>()
        .eq(SysUserEntity::getTenantId, tenantId)
        .eq(SysUserEntity::getUsername, username)
        .eq(SysUserEntity::getDeleted, 0)
        .last("LIMIT 1"));
  }

  private SysUserEntity createUser(Long tenantId, String username, Map<String, Object> userInfo) {
    SysUserEntity user = new SysUserEntity();
    user.tenantId = tenantId;
    user.username = username;
    user.realName = StringUtils.hasText(objStr(userInfo.get("name"))) ? objStr(userInfo.get("name")) : username;
    user.email = StringUtils.hasText(objStr(userInfo.get("email"))) ? objStr(userInfo.get("email")) : null;
    user.passwordHash = passwordEncoder.encode(UUID.randomUUID().toString().replace("-", ""));
    user.role = "TENANT_MEMBER";
    user.status = "ACTIVE";
    user.deleted = 0;
    user.createdAt = OffsetDateTime.now();
    user.updatedAt = OffsetDateTime.now();
    sysUserMapper.insert(user);
    return user;
  }

  private String objStr(Object value) {
    return value == null ? null : String.valueOf(value).trim();
  }

  private String encode(String value) {
    try {
      return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    } catch (Exception e) {
      return value;
    }
  }

  private record StateEntry(Long configId, long createdAt) {
  }

  private record LoginCodeEntry(String token, String username, long createdAt) {
  }

  public record SsoLoginResult(String token, String username) {
  }
}
