package com.lingque.geo.auth.captcha;

import com.aliyun.captcha20230305.Client;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaRequest;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponse;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponseBody;
import com.aliyun.teaopenapi.models.Config;
import com.lingque.geo.common.exception.BizException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@ConditionalOnProperty(name = "lingque.captcha.enabled", havingValue = "true")
@ConfigurationProperties(prefix = "lingque.captcha")
public class AliyunCaptchaVerifier implements CaptchaVerifier {

  private static final Logger logger = LoggerFactory.getLogger(AliyunCaptchaVerifier.class);

  private boolean enabled;
  private String provider = "aliyun";
  private String region = "cn";
  private String prefix;
  private String sceneId;
  private String endpoint = "captcha.cn-shanghai.aliyuncs.com";
  private String accessKeyId;
  private String accessKeySecret;

  private transient Client client;

  /** No-arg constructor — used by Spring when @ConditionalOnProperty matches. */
  AliyunCaptchaVerifier() {
    // Client is created in @PostConstruct after Spring binds @ConfigurationProperties.
  }

  /**
   * Package-private constructor for unit tests.
   * Copies all property fields so that verify() reads from the same source as Spring does.
   */
  AliyunCaptchaVerifier(CaptchaProperties properties, Client client) {
    this.enabled   = properties.isEnabled();
    this.provider  = properties.getProvider();
    this.region    = properties.getRegion();
    this.prefix    = properties.getPrefix();
    this.sceneId   = properties.getSceneId();
    this.endpoint  = properties.getEndpoint();
    this.accessKeyId     = properties.getAccessKeyId();
    this.accessKeySecret = properties.getAccessKeySecret();
    this.client = client;
  }

  /**
   * Called by Spring after constructor and property binding. Creates the Aliyun client
   * and validates required properties.
   */
  @jakarta.annotation.PostConstruct
  void init() {
    validate();
    if (this.client == null) {
      this.client = createClient();
    }
  }

  @Override
  public void verify(String captchaVerifyParam) {
    if (!StringUtils.hasText(captchaVerifyParam)) {
      throw new BizException("请先完成安全验证");
    }

    try {
      VerifyIntelligentCaptchaRequest request = new VerifyIntelligentCaptchaRequest()
          .setCaptchaVerifyParam(captchaVerifyParam)
          .setSceneId(getSceneId());
      VerifyIntelligentCaptchaResponse response = client.verifyIntelligentCaptcha(request);
      VerifyIntelligentCaptchaResponseBody body = response == null ? null : response.getBody();
      VerifyIntelligentCaptchaResponseBody.VerifyIntelligentCaptchaResponseBodyResult result =
          body == null ? null : body.getResult();

      boolean apiSucceeded = body != null && Boolean.TRUE.equals(body.getSuccess());
      boolean verified = result != null && Boolean.TRUE.equals(result.getVerifyResult());
      if (apiSucceeded && verified) {
        return;
      }

      String requestId = body == null ? null : body.getRequestId();
      String code = body == null ? null : body.getCode();
      String verifyCode = result == null ? null : result.getVerifyCode();
      logger.warn("Alibaba Cloud Captcha rejected request: requestId={}, code={}, verifyCode={}",
          requestId, code, verifyCode);
      throw new BizException("安全验证未通过，请重新完成验证");
    } catch (BizException ex) {
      throw ex;
    } catch (Exception ex) {
      logger.error("Alibaba Cloud Captcha verification call failed", ex);
      throw new BizException(503, "安全验证服务暂不可用，请稍后重试");
    }
  }

  private Client createClient() {
    try {
      Config config = new Config()
          .setAccessKeyId(getAccessKeyId())
          .setAccessKeySecret(getAccessKeySecret())
          .setEndpoint(getEndpoint());
      return new Client(config);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to create Aliyun Captcha client: " + e.getMessage(), e);
    }
  }

  private void validate() {
    if (!"aliyun".equals(normalize(getProvider()))) {
      throw new IllegalStateException("LINGQUE_CAPTCHA_PROVIDER must be aliyun");
    }
    if (!"cn".equals(normalize(getRegion())) && !"sgp".equals(normalize(getRegion()))) {
      throw new IllegalStateException("LINGQUE_CAPTCHA_REGION must be cn or sgp");
    }
    requireText(getPrefix(), "LINGQUE_CAPTCHA_PREFIX");
    requireText(getSceneId(), "LINGQUE_CAPTCHA_SCENE_ID");
    requireText(getEndpoint(), "LINGQUE_CAPTCHA_ENDPOINT");
    requireText(getAccessKeyId(), "LINGQUE_CAPTCHA_ACCESS_KEY_ID");
    requireText(getAccessKeySecret(), "LINGQUE_CAPTCHA_ACCESS_KEY_SECRET");
  }

  private static String normalize(String value) {
    return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
  }

  private static void requireText(String value, String name) {
    if (!StringUtils.hasText(value)) {
      throw new IllegalStateException(name + " is required when captcha is enabled");
    }
  }

  // Setters and getters (required for @ConfigurationProperties binding)

  public boolean isEnabled() { return enabled; }
  public void setEnabled(boolean enabled) { this.enabled = enabled; }
  public String getProvider() { return provider; }
  public void setProvider(String provider) { this.provider = provider; }
  public String getRegion() { return region; }
  public void setRegion(String region) { this.region = region; }
  public String getPrefix() { return prefix; }
  public void setPrefix(String prefix) { this.prefix = prefix; }
  public String getSceneId() { return sceneId; }
  public void setSceneId(String sceneId) { this.sceneId = sceneId; }
  public String getEndpoint() { return endpoint; }
  public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
  public String getAccessKeyId() { return accessKeyId; }
  public void setAccessKeyId(String accessKeyId) { this.accessKeyId = accessKeyId; }
  public String getAccessKeySecret() { return accessKeySecret; }
  public void setAccessKeySecret(String accessKeySecret) { this.accessKeySecret = accessKeySecret; }
}
