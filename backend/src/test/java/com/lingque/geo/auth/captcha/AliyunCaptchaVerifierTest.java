package com.lingque.geo.auth.captcha;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.aliyun.captcha20230305.Client;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaRequest;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponse;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponseBody;
import com.lingque.geo.common.exception.BizException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AliyunCaptchaVerifierTest {

  @Mock
  private Client client;

  private CaptchaProperties properties;

  @BeforeEach
  void setUp() {
    properties = new CaptchaProperties();
    properties.setEnabled(true);
    properties.setProvider("aliyun");
    properties.setRegion("cn");
    properties.setPrefix("prefix");
    properties.setSceneId("scene-id");
    properties.setEndpoint("captcha.cn-shanghai.aliyuncs.com");
    properties.setAccessKeyId("test-access-key-id");
    properties.setAccessKeySecret("test-access-key-secret");
  }

  @Test
  void acceptsSuccessfulServerVerification() throws Exception {
    when(client.verifyIntelligentCaptcha(any(VerifyIntelligentCaptchaRequest.class)))
        .thenReturn(response(true, true, "T001"));

    AliyunCaptchaVerifier verifier = new AliyunCaptchaVerifier(properties, client);

    assertDoesNotThrow(() -> verifier.verify("opaque-captcha-verify-param"));
  }

  @Test
  void rejectsFailedServerVerification() throws Exception {
    when(client.verifyIntelligentCaptcha(any(VerifyIntelligentCaptchaRequest.class)))
        .thenReturn(response(true, false, "F015"));

    AliyunCaptchaVerifier verifier = new AliyunCaptchaVerifier(properties, client);

    BizException exception = assertThrows(
        BizException.class,
        () -> verifier.verify("opaque-captcha-verify-param")
    );
    assertEquals(400, exception.getCode());
  }

  @Test
  void failsClosedWhenAliyunCallThrows() throws Exception {
    when(client.verifyIntelligentCaptcha(any(VerifyIntelligentCaptchaRequest.class)))
        .thenThrow(new RuntimeException("network error"));

    AliyunCaptchaVerifier verifier = new AliyunCaptchaVerifier(properties, client);

    BizException exception = assertThrows(
        BizException.class,
        () -> verifier.verify("opaque-captcha-verify-param")
    );
    assertEquals(503, exception.getCode());
  }

  private VerifyIntelligentCaptchaResponse response(
      boolean apiSuccess,
      boolean verifyResult,
      String verifyCode
  ) {
    VerifyIntelligentCaptchaResponseBody.VerifyIntelligentCaptchaResponseBodyResult result =
        new VerifyIntelligentCaptchaResponseBody.VerifyIntelligentCaptchaResponseBodyResult()
            .setVerifyResult(verifyResult)
            .setVerifyCode(verifyCode);
    VerifyIntelligentCaptchaResponseBody body = new VerifyIntelligentCaptchaResponseBody()
        .setSuccess(apiSuccess)
        .setCode("Success")
        .setRequestId("request-id")
        .setResult(result);
    return new VerifyIntelligentCaptchaResponse().setStatusCode(200).setBody(body);
  }
}
