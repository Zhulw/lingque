package com.lingque.geo.auth.captcha;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lingque.captcha.enabled", havingValue = "false", matchIfMissing = true)
public class DisabledCaptchaVerifier implements CaptchaVerifier {

  private static final Logger log = LoggerFactory.getLogger(DisabledCaptchaVerifier.class);

  @Override
  public void verify(String captchaVerifyParam) {
    log.debug("验证码未启用，跳过安全验证");
  }
}
