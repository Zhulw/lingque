package com.lingque.geo.publishing.omnichannel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** DTOs for the tenant-isolated, multi-platform publishing center. */
public final class OmnichannelPublishingDtos {
    private OmnichannelPublishingDtos() {}

    public record PlatformConfigView(
            String platform, String displayName, boolean enabled, String capability,
            String capabilityNote, String docsUrl, String authUrl, String tokenUrl,
            String apiBaseUrl, String clientId, boolean clientSecretConfigured,
            String scopes, String clientIdParam, String clientSecretParam, String codeParam,
            String accessTokenPath, String refreshTokenPath, String openIdPath,
            String expiresInPath, int maxAccountsPerTenant, OffsetDateTime updatedAt) {}

    public record PlatformConfigUpdateRequest(
            Boolean enabled, String capability, String capabilityNote, String docsUrl,
            String authUrl, String tokenUrl, String apiBaseUrl, String clientId,
            String clientSecret, String scopes, String clientIdParam, String clientSecretParam,
            String codeParam, String accessTokenPath, String refreshTokenPath, String openIdPath,
            String expiresInPath, Integer maxAccountsPerTenant) {}

    public record AccountView(
            String id, String platform, String platformName, String accountName,
            String externalAccountId, String authorizationMode, String authStatus,
            OffsetDateTime expiresAt, OffsetDateTime lastCheckedAt, String lastError,
            OffsetDateTime createdAt) {}

    public record AssistedAccountRequest(
            @NotBlank String platform,
            @NotBlank String accountName) {}

    /** A pairing request used by the local publishing assistant. The browser
     * creates this record; the assistant only receives the one-time token and
     * never receives a platform password or cookie from the server. */
    public record AssistantPairingRequest(
            @NotBlank String platform,
            @NotBlank String accountName,
            String accountId) {}

    public record AssistantPairingResponse(
            String pairingId, String pairingToken, String platform, String platformName,
            String status, String officialUrl, OffsetDateTime expiresAt, String accountId) {}

    public record AssistantPairingStatusResponse(
            String pairingId, String platform, String platformName, String status,
            String officialUrl, OffsetDateTime expiresAt, String accountId,
            AccountView account, String lastError) {}

    public record AssistantStatusUpdateRequest(
            @NotBlank String pairingToken,
            @NotBlank String status,
            String accountName,
            String externalAccountId,
            Long expiresInSeconds,
            String errorMessage,
            String deviceName,
            String agentVersion) {}

    public record AssistantDeliveryStatusRequest(
            @NotBlank String pairingToken,
            @NotBlank String status,
            String errorMessage) {}

    public record OAuthStartResponse(String platform, String authorizeUrl, OffsetDateTime expiresAt) {}

    public record DouyinQrSessionResponse(
            String sessionId,
            String qrCodeData,
            String authUrl,
            OffsetDateTime expiresAt) {}

    public record DouyinQrStatusResponse(
            String sessionId,
            String status,
            String accountName,
            String avatarUrl,
            AccountView account) {}

    public record DouyinQrConfirmRequest(
            @NotBlank String sessionId,
            String accountName,
            String avatarUrl) {}

    public record PublishRequest(
            @NotNull Long articleId,
            @NotEmpty List<Long> accountIds,
            OffsetDateTime scheduleAt,
            Boolean riskConfirmed) {}

    public record DeliveryView(
            String id, String accountId, String platform, String accountName,
            String status, String publishUrl, String externalId, Map<String, Object> assistPayload,
            String errorCode, String errorMessage, int attempts, OffsetDateTime nextRetryAt,
            OffsetDateTime confirmedAt, OffsetDateTime updatedAt) {}

    public record JobView(
            String id, String articleId, String title, OffsetDateTime scheduleAt, String status,
            boolean riskConfirmed, int successCount, int failedCount, int assistedCount,
            OffsetDateTime startedAt, OffsetDateTime finishedAt, OffsetDateTime createdAt,
            List<DeliveryView> deliveries) {}

    public record DouyinQrSessionInfoResponse(
            String sessionId,
            String platform,
            String status,
            boolean valid,
            OffsetDateTime expiresAt) {}
}
