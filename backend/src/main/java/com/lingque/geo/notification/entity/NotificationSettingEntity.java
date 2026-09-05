package com.lingque.geo.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.sql.Timestamp;

@TableName("notification_setting")
public class NotificationSettingEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("tenant_id")
    private Long tenantId;

    @TableField("user_id")
    private Long userId;

    @TableField("visibility_change")
    private Boolean visibilityChange;

    @TableField("competitor_replace")
    private Boolean competitorReplace;

    @TableField("alert_threshold")
    private BigDecimal alertThreshold;

    @TableField("email_notification")
    private Boolean emailNotification;

    @TableField("webhook_url")
    private String webhookUrl;

    @TableField("recipient_email")
    private String recipientEmail;

    @TableField("smtp_host")
    private String smtpHost;

    @TableField("smtp_port")
    private Integer smtpPort;

    @TableField("smtp_username")
    private String smtpUsername;

    @TableField("smtp_password")
    private String smtpPassword;

    @TableField("weekly_digest_enabled")
    private Boolean weeklyDigestEnabled;

    @TableField("last_digest_sent_at")
    private Timestamp lastDigestSentAt;

    /** AI 流量归因日报/周报订阅开关（复用 SMTP 与收件邮箱） */
    @TableField("referral_digest_enabled")
    private Boolean referralDigestEnabled;

    @TableField("referral_digest_frequency")
    private String referralDigestFrequency;

    @TableField("last_referral_digest_sent_at")
    private Timestamp lastReferralDigestSentAt;

    @TableField("deleted")
    private Integer deleted;

    @TableField("created_at")
    private Timestamp createdAt;

    @TableField("updated_at")
    private Timestamp updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Boolean getVisibilityChange() {
        return visibilityChange;
    }

    public void setVisibilityChange(Boolean visibilityChange) {
        this.visibilityChange = visibilityChange;
    }

    public Boolean getCompetitorReplace() {
        return competitorReplace;
    }

    public void setCompetitorReplace(Boolean competitorReplace) {
        this.competitorReplace = competitorReplace;
    }

    public BigDecimal getAlertThreshold() {
        return alertThreshold;
    }

    public void setAlertThreshold(BigDecimal alertThreshold) {
        this.alertThreshold = alertThreshold;
    }

    public Boolean getEmailNotification() {
        return emailNotification;
    }

    public void setEmailNotification(Boolean emailNotification) {
        this.emailNotification = emailNotification;
    }

    public String getWebhookUrl() { return webhookUrl; }
    public void setWebhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; }

    public String getRecipientEmail() { return recipientEmail; }
    public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }

    public String getSmtpHost() { return smtpHost; }
    public void setSmtpHost(String smtpHost) { this.smtpHost = smtpHost; }

    public Integer getSmtpPort() { return smtpPort; }
    public void setSmtpPort(Integer smtpPort) { this.smtpPort = smtpPort; }

    public String getSmtpUsername() { return smtpUsername; }
    public void setSmtpUsername(String smtpUsername) { this.smtpUsername = smtpUsername; }

    public String getSmtpPassword() { return smtpPassword; }
    public void setSmtpPassword(String smtpPassword) { this.smtpPassword = smtpPassword; }

    public Boolean getWeeklyDigestEnabled() { return weeklyDigestEnabled; }
    public void setWeeklyDigestEnabled(Boolean weeklyDigestEnabled) { this.weeklyDigestEnabled = weeklyDigestEnabled; }

    public Timestamp getLastDigestSentAt() { return lastDigestSentAt; }
    public void setLastDigestSentAt(Timestamp lastDigestSentAt) { this.lastDigestSentAt = lastDigestSentAt; }

    public Boolean getReferralDigestEnabled() { return referralDigestEnabled; }
    public void setReferralDigestEnabled(Boolean referralDigestEnabled) { this.referralDigestEnabled = referralDigestEnabled; }

    public String getReferralDigestFrequency() { return referralDigestFrequency; }
    public void setReferralDigestFrequency(String referralDigestFrequency) { this.referralDigestFrequency = referralDigestFrequency; }

    public Timestamp getLastReferralDigestSentAt() { return lastReferralDigestSentAt; }
    public void setLastReferralDigestSentAt(Timestamp lastReferralDigestSentAt) { this.lastReferralDigestSentAt = lastReferralDigestSentAt; }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
