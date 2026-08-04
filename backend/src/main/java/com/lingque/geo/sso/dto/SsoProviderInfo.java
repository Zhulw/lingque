package com.lingque.geo.sso.dto;

/**
 * 登录页展示的公开 SSO 提供方信息（不包含敏感配置）
 */
public record SsoProviderInfo(
    String providerName,
    String providerType,
    String authorizeUrl
) {
}
