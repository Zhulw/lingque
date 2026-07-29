package com.lingque.geo.certification.dto;

import com.lingque.geo.certification.entity.EnterpriseCertificationEntity;
import com.lingque.geo.file.entity.FileRecordEntity;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record EnterpriseCertificationResponse(
    String id,
    String tenantId,
    String tenantName,
    String companyName,
    String unifiedSocialCreditCode,
    String legalRepresentative,
    String enterpriseType,
    String registeredCapital,
    LocalDate establishedDate,
    String registeredAddress,
    String businessScope,
    String registrationAuthority,
    String licenseFileId,
    String licenseFileName,
    String licenseFileType,
    String licenseDownloadUrl,
    String licenseThumbnailUrl,
    String status,
    String rejectReason,
    OffsetDateTime submittedAt,
    OffsetDateTime reviewedAt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    String submittedBy,
    String submitterRole
) {

  public static EnterpriseCertificationResponse unverified(String tenantId, String tenantName) {
    return new EnterpriseCertificationResponse(
        null,
        tenantId,
        tenantName,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        "UNVERIFIED",
        null,
        null,
        null,
        null,
        null,
        null,
        null
    );
  }

  public static EnterpriseCertificationResponse from(
      EnterpriseCertificationEntity entity,
      FileRecordEntity licenseFile,
      String tenantName
  ) {
    return from(entity, licenseFile, tenantName, null, null);
  }

  public static EnterpriseCertificationResponse from(
      EnterpriseCertificationEntity entity,
      FileRecordEntity licenseFile,
      String tenantName,
      String submitterUserName,
      String submitterRole
  ) {
    String fileId = entity.licenseFileId == null ? null : String.valueOf(entity.licenseFileId);
    String tenantIdStr = entity.tenantId == null ? null : String.valueOf(entity.tenantId);
    return new EnterpriseCertificationResponse(
        String.valueOf(entity.id),
        tenantIdStr,
        tenantName,
        entity.companyName,
        entity.unifiedSocialCreditCode,
        entity.legalRepresentative,
        entity.enterpriseType,
        entity.registeredCapital,
        entity.establishedDate,
        entity.registeredAddress,
        entity.businessScope,
        entity.registrationAuthority,
        fileId,
        licenseFile == null ? null : licenseFile.originalName,
        licenseFile == null ? null : licenseFile.fileType,
        fileId == null ? null : "/api/v1/files/" + fileId + "/download",
        licenseFile == null || licenseFile.thumbnailUrl == null ? null : licenseFile.thumbnailUrl,
        entity.status,
        entity.rejectReason,
        entity.submittedAt,
        entity.reviewedAt,
        entity.createdAt,
        entity.updatedAt,
        submitterUserName,
        submitterRole
    );
  }
}
