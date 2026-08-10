package com.lingque.geo.auth.captcha;

import org.springframework.beans.factory.annotation.Autowired;
import com.aliyun.captcha20230305.Client;
import org.springframework.beans.factory.annotation.Autowired;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaRequest;
import org.springframework.beans.factory.annotation.Autowired;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponse;
import org.springframework.beans.factory.annotation.Autowired;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponseBody;
import org.springframework.beans.factory.annotation.Autowired;
import com.aliyun.teaopenapi.models.Config;
import org.springframework.beans.factory.annotation.Autowired;
import com.lingque.geo.common.exception.BizException;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;

@Component
@ConditionalOnProperty(name = "lingque.captcha.enabled", havingValue = "true")
public class AliyunCaptchaVerifier implements CaptchaVerifier {

  private static final Logger logger = LoggerFactory.getLogger(AliyunCaptchaVerifier.class);

  private final CaptchaProperties properties;
  private final Client client;

    @Autowired
  public AliyunCaptchaVerifier(CaptchaProperties properties) throws Exception {
    this(properties, createClient(properties));
  }

  AliyunCaptchaVerifier(CaptchaProperties properties, Client client) {
    validateProperties(properties);
    this.properties = properties;
    this.client = client;
  }

  @Override
  public void verify(String captchaVerifyParam) {
    if (!StringUtils.hasText(captchaVerifyParam)) {
      throw new BizException("请先完成安全验证");
    }

    try {
      VerifyIntelligentCaptchaRequest request = new VerifyIntelligentCaptchaRequest()
          .setCaptchaVerifyParam(captchaVerifyParam)
          .setSceneId(properties.getSceneId());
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

  private static Client createClient(CaptchaProperties properties) throws Exception {
    validateProperties(properties);
    Config config = new Config()
        .setAccessKeyId(properties.getAccessKeyId())
        .setAccessKeySecret(properties.getAccessKeySecret())
        .setEndpoint(properties.getEndpoint());
    return new Client(config);
  }

  private static void validateProperties(CaptchaProperties properties) {
    if (!"aliyun".equals(normalize(properties.getProvider()))) {
      throw new IllegalStateException("LINGQUE_CAPTCHA_PROVIDER must be aliyun");
    }
    if (!"cn".equals(normalize(properties.getRegion()))
        && !"sgp".equals(normalize(properties.getRegion()))) {
      throw new IllegalStateException("LINGQUE_CAPTCHA_REGION must be cn or sgp");
    }
    requireText(properties.getPrefix(), "LINGQUE_CAPTCHA_PREFIX");
    requireText(properties.getSceneId(), "LINGQUE_CAPTCHA_SCENE_ID");
    requireText(properties.getEndpoint(), "LINGQUE_CAPTCHA_ENDPOINT");
    requireText(properties.getAccessKeyId(), "LINGQUE_CAPTCHA_ACCESS_KEY_ID");
    requireText(properties.getAccessKeySecret(), "LINGQUE_CAPTCHA_ACCESS_KEY_SECRET");
  }

  private static String normalize(String value) {
    return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
  }

  private static void requireText(String value, String name) {
    if (!StringUtils.hasText(value)) {
      throw new IllegalStateException(name + " is required when captcha is enabled");
    }
  }
}
