package com.lingque.geo.notification;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Properties;

import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.notification.entity.NotificationSettingEntity;
import org.springframework.util.StringUtils;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final boolean configured;

    public MailService(org.springframework.core.env.Environment env) {
        String host = env.getProperty("lingque.mail.host", "");
        this.configured = !host.isBlank();

        if (configured) {
            String username = env.getProperty("lingque.mail.username", "");
            JavaMailSenderImpl sender = new JavaMailSenderImpl();
            sender.setHost(host);
            sender.setPort(Integer.parseInt(env.getProperty("lingque.mail.port", "587")));
            sender.setUsername(username);
            sender.setPassword(env.getProperty("lingque.mail.password", ""));
            sender.setProtocol(env.getProperty("lingque.mail.protocol", "smtp"));

            Properties props = sender.getJavaMailProperties();
            props.put("mail.smtp.auth", env.getProperty("lingque.mail.properties.mail.smtp.auth", "true"));
            props.put("mail.smtp.starttls.enable", env.getProperty("lingque.mail.properties.mail.smtp.starttls.enable", "true"));
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "10000");
            props.put("mail.smtp.writetimeout", "10000");

            this.mailSender = sender;
            this.fromAddress = username;
            log.info("邮件服务已配置: host={}, port={}", host, sender.getPort());
        } else {
            this.mailSender = null;
            this.fromAddress = null;
            log.info("邮件服务未配置（LINGQUE_MAIL_HOST 为空），邮件发送功能已禁用");
        }
    }

    public boolean isConfigured() {
        return configured;
    }

    public boolean sendAlertEmail(String to, String subject, String htmlBody) {
        return sendAlertEmail(to, subject, htmlBody, (NotificationSettingEntity) null);
    }

    public boolean sendAlertEmail(String to, String subject, String htmlBody, NotificationSettingEntity setting) {
        JavaMailSender senderToUse = this.mailSender;
        String fromAddressToUse = this.fromAddress;

        if (setting != null && StringUtils.hasText(setting.getSmtpHost())
                && StringUtils.hasText(setting.getSmtpUsername())
                && StringUtils.hasText(setting.getSmtpPassword())) {
            JavaMailSenderImpl impl = new JavaMailSenderImpl();
            impl.setHost(setting.getSmtpHost().trim());
            int port = setting.getSmtpPort() != null && setting.getSmtpPort() > 0 ? setting.getSmtpPort() : 465;
            impl.setPort(port);
            impl.setUsername(setting.getSmtpUsername().trim());
            impl.setPassword(setting.getSmtpPassword().trim());
            impl.setProtocol("smtp");

            Properties props = impl.getJavaMailProperties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.connectiontimeout", "15000");
            props.put("mail.smtp.timeout", "15000");
            props.put("mail.smtp.writetimeout", "15000");

            if (port == 465 || port == 994) {
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.ssl.trust", "*");
                props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
                props.put("mail.smtp.socketFactory.port", String.valueOf(port));
                props.put("mail.smtp.starttls.enable", "false");
            } else {
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.ssl.enable", "false");
            }

            senderToUse = impl;
            fromAddressToUse = setting.getSmtpUsername().trim();
        }

        if (senderToUse == null) {
            log.warn("邮件服务未配置（无论是环境变量还是系统设置），跳过发送邮件到 {}", to);
            return false;
        }
        if (!StringUtils.hasText(to)) {
            log.warn("收件邮箱地址为空，跳过发送邮件");
            return false;
        }

        try {
            MimeMessage message = senderToUse.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to.split(","));
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            helper.setFrom(fromAddressToUse);

            senderToUse.send(message);
            log.info("预警邮件已成功发送: to={}, subject={}", to, subject);
            return true;
        } catch (Exception e) {
            log.error("发送预警邮件失败: to={}, error={}", to, e.getMessage());
            throw new BizException("发送邮件失败: " + e.getMessage());
        }
    }

    public String buildAlertEmailHtml(String brandName, String alertTitle, String alertContent,
                                       String severity, String alertType) {
        String severityColor = "HIGH".equals(severity) ? "#dc2626" : "#f59e0b";
        String severityLabel = "HIGH".equals(severity) ? "高" : "中";

        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #f5f5f5; margin: 0; padding: 20px;">
              <div style="max-width: 600px; margin: 0 auto; background: #fff; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,0.08);">
                <div style="background: %s; padding: 24px; color: #fff;">
                  <h1 style="margin: 0; font-size: 20px;">%s GEO 预警通知</h1>
                </div>
                <div style="padding: 24px;">
                  <table style="width: 100%%; border-collapse: collapse; margin-bottom: 20px;">
                    <tr><td style="padding: 8px 12px; color: #6b7280; width: 80px;">品牌</td><td style="padding: 8px 12px; font-weight: 600;">%s</td></tr>
                    <tr><td style="padding: 8px 12px; color: #6b7280;">类型</td><td style="padding: 8px 12px;">%s</td></tr>
                    <tr><td style="padding: 8px 12px; color: #6b7280;">级别</td><td style="padding: 8px 12px;"><span style="display: inline-block; padding: 2px 10px; border-radius: 20px; font-size: 12px; color: #fff; background: %s;">%s</span></td></tr>
                  </table>
                  <div style="border-left: 3px solid %s; padding: 12px 16px; background: #f9fafb; border-radius: 0 8px 8px 0; margin-bottom: 20px;">
                    <p style="margin: 0 0 8px; font-weight: 600; color: #1f2937;">%s</p>
                    <p style="margin: 0; color: #4b5563; line-height: 1.6;">%s</p>
                  </div>
                  <a href="%s" style="display: inline-block; padding: 10px 24px; background: #2563eb; color: #fff; text-decoration: none; border-radius: 8px; font-weight: 500;">查看详情</a>
                  <p style="margin-top: 24px; font-size: 12px; color: #9ca3af; text-align: center;">此邮件由灵雀 GEO 增长平台自动发送</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(
                severityColor, brandName != null ? brandName : "灵雀",
                brandName != null ? brandName : "-",
                alertType, severityColor, severityLabel,
                severityColor, alertTitle, alertContent,
                "http://www.lingquegeo.com/workspace/alert"
            );
    }
}
