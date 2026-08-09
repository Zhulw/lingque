package com.lingque.geo.sso.dto;

import com.lingque.geo.sso.entity.SsoConfigEntity;

public record SsoConfigResponse(
    Long id,
    Long tenantId,
    String providerName,
    String providerType,
    String clientId,
    Boolean enabled,
    Boolean autoCreateUser,
    String authorizationUri,
    String tokenUri,
    String userinfoUri,
    String scopes,
    String createdAt,
    String updatedAt
) {
  public static SsoConfigResponse from(SsoConfigEntity entity) {
    return new SsoConfigResponse(
        entity.id,
        entity.tenantId,
        entity.providerName,
        entity.providerType,
        entity.clientId,
        entity.enabled != null && entity.enabled == 1,
        entity.autoCreateUser != null && entity.autoCreateUser == 1,
        entity.authorizationUri,
        entity.tokenUri,
        entity.userinfoUri,
        entity.scopes,
        entity.createdAt != null ? entity.createdAt.toString() : null,
        entity.updatedAt != null ? entity.updatedAt.toString() : null
    );
  }
}
