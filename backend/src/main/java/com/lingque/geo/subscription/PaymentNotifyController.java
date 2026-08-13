package com.lingque.geo.subscription;

import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.service.RechargeService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recharge")
public class PaymentNotifyController {

  private static final Logger log = LoggerFactory.getLogger(PaymentNotifyController.class);

  private final RechargeService rechargeService;

  public PaymentNotifyController(RechargeService rechargeService) {
    this.rechargeService = rechargeService;
  }

    /**
     * Handles payment platform callbacks. Returns 200 "success" on successful processing so the
     * payment provider stops retrying. Returns 4xx with a plain-text error message on
     * verification or validation failures so the provider can record the failure and stop polling.
     */
    @PostMapping(
        value = "/orders/{orderNo}/notify",
        produces = MediaType.TEXT_PLAIN_VALUE
    )
    public ResponseEntity<String> handlePaymentNotify(@PathVariable String orderNo,
                                                    HttpServletRequest request) {
        try {
            rechargeService.processPaymentCallback(orderNo, extractRequestParams(request));
            return ResponseEntity.ok("success");
        } catch (BizException e) {
            // Tell the payment provider not to retry — a 4xx status stops their webhook loop.
            log.warn("Payment notify rejected: orderNo={}, reason={}", orderNo, e.getMessage());
            return ResponseEntity.badRequest().body("fail: " + e.getMessage());
        }
    }

  private Map<String, String> extractRequestParams(HttpServletRequest request) {
    Map<String, String> params = new HashMap<>();
    Enumeration<String> names = request.getParameterNames();
    while (names.hasMoreElements()) {
      String name = names.nextElement();
      params.put(name, request.getParameter(name));
    }

    String contentType = request.getContentType();
    if (contentType != null && contentType.toLowerCase().contains(MediaType.APPLICATION_JSON_VALUE)) {
      try (BufferedReader reader = request.getReader()) {
        String body = reader.lines().collect(Collectors.joining(System.lineSeparator()));
        if (!body.isBlank()) {
          params.put("body", body);
        }
      } catch (IOException e) {
        throw new IllegalStateException("无法读取支付回调报文", e);
      }
    }

    putHeader(params, request, "Wechatpay-Serial");
    putHeader(params, request, "Wechatpay-Nonce");
    putHeader(params, request, "Wechatpay-Signature");
    putHeader(params, request, "Wechatpay-Timestamp");
    putHeader(params, request, "Wechatpay-Signature-Type");
    return params;
  }

  private void putHeader(Map<String, String> params, HttpServletRequest request, String name) {
    String value = request.getHeader(name);
    if (value != null && !value.isBlank()) {
      params.put(name, value);
    }
  }
}
