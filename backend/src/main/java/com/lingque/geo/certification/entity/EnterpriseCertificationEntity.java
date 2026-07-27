package com.lingque.geo.certification.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@TableName("enterprise_certification")
public class EnterpriseCertificationEntity {

  @TableId(type = IdType.ASSIGN_ID)
  public Long id;

  public Long tenantId;
  public String companyName;
  public String unifiedSocialCreditCode;
  public String legalRepresentative;
  public String enterpriseType;
  public String registeredCapital;
  public LocalDate establishedDate;
  public String registeredAddress;
  public String businessScope;
  public String registrationAuthority;
  public Long licenseFileId;
  public String status;
  public Long submittedBy;
  public OffsetDateTime submittedAt;
  public Long reviewedBy;
  public OffsetDateTime reviewedAt;
  public String rejectReason;

  @TableLogic
  public Integer deleted;

  @TableField(fill = FieldFill.INSERT)
  public OffsetDateTime createdAt;

  @TableField(fill = FieldFill.INSERT_UPDATE)
  public OffsetDateTime updatedAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
  public String getCompanyName() { return companyName; }
  public void setCompanyName(String companyName) { this.companyName = companyName; }
  public String getUnifiedSocialCreditCode() { return unifiedSocialCreditCode; }
  public void setUnifiedSocialCreditCode(String unifiedSocialCreditCode) {
    this.unifiedSocialCreditCode = unifiedSocialCreditCode;
  }
  public String getLegalRepresentative() { return legalRepresentative; }
  public void setLegalRepresentative(String legalRepresentative) {
    this.legalRepresentative = legalRepresentative;
  }
  public String getEnterpriseType() { return enterpriseType; }
  public void setEnterpriseType(String enterpriseType) { this.enterpriseType = enterpriseType; }
  public String getRegisteredCapital() { return registeredCapital; }
  public void setRegisteredCapital(String registeredCapital) { this.registeredCapital = registeredCapital; }
  public LocalDate getEstablishedDate() { return establishedDate; }
  public void setEstablishedDate(LocalDate establishedDate) { this.establishedDate = establishedDate; }
  public String getRegisteredAddress() { return registeredAddress; }
  public void setRegisteredAddress(String registeredAddress) { this.registeredAddress = registeredAddress; }
  public String getBusinessScope() { return businessScope; }
  public void setBusinessScope(String businessScope) { this.businessScope = businessScope; }
  public String getRegistrationAuthority() { return registrationAuthority; }
  public void setRegistrationAuthority(String registrationAuthority) {
    this.registrationAuthority = registrationAuthority;
  }
  public Long getLicenseFileId() { return licenseFileId; }
  public void setLicenseFileId(Long licenseFileId) { this.licenseFileId = licenseFileId; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public Long getSubmittedBy() { return submittedBy; }
  public void setSubmittedBy(Long submittedBy) { this.submittedBy = submittedBy; }
  public OffsetDateTime getSubmittedAt() { return submittedAt; }
  public void setSubmittedAt(OffsetDateTime submittedAt) { this.submittedAt = submittedAt; }
  public Long getReviewedBy() { return reviewedBy; }
  public void setReviewedBy(Long reviewedBy) { this.reviewedBy = reviewedBy; }
  public OffsetDateTime getReviewedAt() { return reviewedAt; }
  public void setReviewedAt(OffsetDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
  public String getRejectReason() { return rejectReason; }
  public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
  public Integer getDeleted() { return deleted; }
  public void setDeleted(Integer deleted) { this.deleted = deleted; }
  public OffsetDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
  public OffsetDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
