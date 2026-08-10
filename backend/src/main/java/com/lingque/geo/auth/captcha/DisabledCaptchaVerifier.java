package com.lingque.geo.auth.captcha;

import com.lingque.geo.common.exception.BizException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lingque.captcha.enabled", havingValue = "false", matchIfMissing = true)
public class DisabledCaptchaVerifier implements CaptchaVerifier {

  @Override
  public void verify(String captchaVerifyParam) {
    throw new BizException(503, "安全验证服务暂不可用，请稍后重试");
  }
}
