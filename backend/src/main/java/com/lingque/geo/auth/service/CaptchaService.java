package com.lingque.geo.auth.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class CaptchaService {

    private final Map<String, CaptchaSession> sessionMap = new ConcurrentHashMap<>();

    public static record SliderCaptchaData(
            String sessionId,
            int targetX,
            int yPosition
    ) {}

    public static record CaptchaVerifyResult(
            boolean success,
            String captchaToken,
            String message
    ) {}

    private static class CaptchaSession {
        final String sessionId;
        final int targetX;
        final int yPosition;
        final long expireAt;
        String captchaToken;
        boolean verified = false;

        CaptchaSession(String sessionId, int targetX, int yPosition, long expireAt) {
            this.sessionId = sessionId;
            this.targetX = targetX;
            this.yPosition = yPosition;
            this.expireAt = expireAt;
        }
    }

    public SliderCaptchaData generateSliderCaptcha() {
        cleanExpiredSessions();
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        // 生成 50 到 230 之间的随机滑块凹槽目标 X 坐标 (基准宽度 300px)
        int targetX = 50 + (int) (Math.random() * 180);
        int yPosition = 20 + (int) (Math.random() * 80);
        long expireAt = System.currentTimeMillis() + 5 * 60 * 1000L; // 5分钟有效

        sessionMap.put(sessionId, new CaptchaSession(sessionId, targetX, yPosition, expireAt));
        return new SliderCaptchaData(sessionId, targetX, yPosition);
    }

    public CaptchaVerifyResult verifySlider(String sessionId, int moveX) {
        cleanExpiredSessions();
        CaptchaSession session = sessionMap.get(sessionId);
        if (session == null) {
            return new CaptchaVerifyResult(false, null, "验证会话已过期，请刷新图片重新验证");
        }
        // 允许 ±10px 容错
        int diff = Math.abs(session.targetX - moveX);
        if (diff <= 10) {
            String token = "cap_tok_" + UUID.randomUUID().toString().replace("-", "");
            session.verified = true;
            session.captchaToken = token;
            return new CaptchaVerifyResult(true, token, "验证成功");
        }

        return new CaptchaVerifyResult(false, null, "拼图未对齐，请重新拖拽");
    }

    public boolean validateCaptchaToken(String captchaToken) {
        if (captchaToken == null || captchaToken.isBlank()) {
            return false;
        }

        cleanExpiredSessions();
        for (Map.Entry<String, CaptchaSession> entry : sessionMap.entrySet()) {
            CaptchaSession session = entry.getValue();
            if (session.verified && captchaToken.equals(session.captchaToken)) {
                // 一次性令牌，消费后作废
                sessionMap.remove(entry.getKey());
                return true;
            }
        }
        return false;
    }

    private void cleanExpiredSessions() {
        long now = System.currentTimeMillis();
        sessionMap.entrySet().removeIf(e -> now > e.getValue().expireAt);
    }
}
