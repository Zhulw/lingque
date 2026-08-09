package com.lingque.geo.sso.dto;

public record SsoConfigRequest(
    String providerName,
    String providerType,
    String clientId,
    String clientSecret,
    String authorizationUri,
    String tokenUri,
    String userinfoUri,
    String scopes,
    Boolean enabled,
    Boolean autoCreateUser
) {
}
