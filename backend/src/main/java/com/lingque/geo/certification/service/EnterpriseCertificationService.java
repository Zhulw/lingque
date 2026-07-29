package com.lingque.geo.certification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.certification.dto.EnterpriseCertificationResponse;
import com.lingque.geo.certification.dto.EnterpriseCertificationReviewRequest;
import com.lingque.geo.certification.dto.EnterpriseCertificationSubmitRequest;
import com.lingque.geo.certification.entity.EnterpriseCertificationEntity;
import com.lingque.geo.certification.mapper.EnterpriseCertificationMapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.file.entity.FileRecordEntity;
import com.lingque.geo.file.mapper.FileRecordMapper;
import com.lingque.geo.file.service.FileService;
import com.lingque.geo.tenant.entity.TenantEntity;
import com.lingque.geo.tenant.mapper.TenantMapper;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import com.lingque.geo.subscription.entity.TenantWalletEntity;
import com.lingque.geo.subscription.mapper.TenantWalletMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class EnterpriseCertificationService
    extends ServiceImpl<EnterpriseCertificationMapper, EnterpriseCertificationEntity> {

  private static final String STATUS_PENDING = "PENDING";
  private static final String STATUS_APPROVED = "APPROVED";
  private static final String STATUS_REJECTED = "REJECTED";
  private static final Set<String> LICENSE_FILE_TYPES = Set.of("jpg", "jpeg", "png", "webp", "pdf");

  private final TenantGuard tenantGuard;
  private final FileRecordMapper fileRecordMapper;
  private final FileService fileService;
  private final TenantMapper tenantMapper;
  private final SysUserMapper sysUserMapper;
  private final TenantWalletMapper tenantWalletMapper;

  public EnterpriseCertificationService(
      TenantGuard tenantGuard,
      FileRecordMapper fileRecordMapper,
      FileService fileService,
      TenantMapper tenantMapper,
      SysUserMapper sysUserMapper,
      TenantWalletMapper tenantWalletMapper
  ) {
    this.tenantGuard = tenantGuard;
    this.fileRecordMapper = fileRecordMapper;
    this.fileService = fileService;
    this.tenantMapper = tenantMapper;
    this.sysUserMapper = sysUserMapper;
    this.tenantWalletMapper = tenantWalletMapper;
  }

  public EnterpriseCertificationResponse getCurrent() {
    Long tenantId = tenantGuard.getTenantIdOrNull();
    Long userId = tenantGuard.requireUserId();
    EnterpriseCertificationEntity entity = null;
    if (tenantId != null) {
      entity = getByTenantId(tenantId);
    }
    if (entity == null && userId != null) {
      entity = getBySubmittedBy(userId);
    }

    if (entity == null) {
      String tenantName = tenantId != null ? loadTenant(tenantId).name : "未实名认证账号";
      return EnterpriseCertificationResponse.unverified(tenantId == null ? "0" : String.valueOf(tenantId), tenantName);
    }

    String tenantName = entity.tenantId != null ? loadTenant(entity.tenantId).name : entity.companyName;
    FileRecordEntity file = entity.licenseFileId == null ? null : fileRecordMapper.selectById(entity.licenseFileId);
    return EnterpriseCertificationResponse.from(entity, file, tenantName);
  }

  @Transactional
  public EnterpriseCertificationResponse submit(EnterpriseCertificationSubmitRequest request) {
    Long tenantId = tenantGuard.getTenantIdOrNull();
    Long userId = tenantGuard.requireUserId();
    EnterpriseCertificationEntity entity = tenantId != null ? getByTenantId(tenantId) : getBySubmittedBy(userId);

    if (entity != null && STATUS_PENDING.equals(entity.status)) {
      throw new BizException("认证资料正在审核中，请勿重复提交");
    }
    if (entity != null && STATUS_APPROVED.equals(entity.status)) {
      throw new BizException("企业已完成实名认证，如需变更请联系平台客服");
    }
    if (request.establishedDate().isAfter(LocalDate.now())) {
      throw new BizException("成立日期不能晚于当前日期");
    }

    FileRecordEntity licenseFile = validateLicenseFile(tenantId, userId, request.licenseFileId());
    OffsetDateTime now = OffsetDateTime.now();

    if (entity == null) {
      entity = new EnterpriseCertificationEntity();
      entity.tenantId = tenantId;
      entity.deleted = 0;
    }

    entity.companyName = request.companyName().trim();
    entity.unifiedSocialCreditCode = request.unifiedSocialCreditCode().trim().toUpperCase(Locale.ROOT);
    entity.legalRepresentative = request.legalRepresentative().trim();
    entity.enterpriseType = request.enterpriseType().trim();
    entity.registeredCapital = normalizeNullable(request.registeredCapital());
    entity.establishedDate = request.establishedDate();
    entity.registeredAddress = request.registeredAddress().trim();
    entity.businessScope = request.businessScope().trim();
    entity.registrationAuthority = request.registrationAuthority().trim();
    entity.licenseFileId = licenseFile.id;
    entity.status = STATUS_PENDING;
    entity.submittedBy = userId;
    entity.submittedAt = now;
    entity.reviewedBy = null;
    entity.reviewedAt = null;
    entity.rejectReason = null;

    if (entity.id == null) {
      save(entity);
    } else {
      updateById(entity);
    }

    String tenantName = tenantId != null ? loadTenant(tenantId).name : entity.companyName;
    return EnterpriseCertificationResponse.from(entity, licenseFile, tenantName);
  }

  public PageResponse<EnterpriseCertificationResponse> pageForReview(
      long pageNo,
      long pageSize,
      String status,
      String keyword
  ) {
    tenantGuard.requirePlatformAdmin();

    LambdaQueryWrapper<EnterpriseCertificationEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(EnterpriseCertificationEntity::getDeleted, 0);

    String normalizedStatus = normalizeStatus(status);
    if (StringUtils.hasText(normalizedStatus)) {
      wrapper.eq(EnterpriseCertificationEntity::getStatus, normalizedStatus);
    }

    if (StringUtils.hasText(keyword)) {
      String query = keyword.trim();
      wrapper.and(item -> item
          .like(EnterpriseCertificationEntity::getCompanyName, query)
          .or()
          .like(EnterpriseCertificationEntity::getUnifiedSocialCreditCode, query));
    }

    wrapper.orderByDesc(EnterpriseCertificationEntity::getSubmittedAt);
    Page<EnterpriseCertificationEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<EnterpriseCertificationResponse> records = resultPage.getRecords()
        .stream()
        .map(entity -> {
          String submitterUserName = null;
          String submitterRole = null;
          if (entity.submittedBy != null) {
            SysUserEntity submitter = sysUserMapper.selectById(entity.submittedBy);
            if (submitter != null) {
              submitterUserName = submitter.username;
              submitterRole = submitter.role;
            }
          }
          return EnterpriseCertificationResponse.from(
              entity,
              entity.licenseFileId == null
                  ? null
                  : fileRecordMapper.selectById(entity.licenseFileId),
              entity.tenantId != null ? loadTenant(entity.tenantId).name : entity.companyName,
              submitterUserName,
              submitterRole
          );
        })
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public FileService.DownloadFile getLicenseForReview(String id) {
    tenantGuard.requirePlatformAdmin();
    EnterpriseCertificationEntity entity = loadById(id);
    return fileService.getDownloadFileForPlatformReview(
        String.valueOf(entity.licenseFileId),
        entity.tenantId
    );
  }

  @Transactional
  public EnterpriseCertificationResponse review(
      String id,
      EnterpriseCertificationReviewRequest request
  ) {
    tenantGuard.requirePlatformAdmin();
    Long reviewerId = tenantGuard.requireUserId();
    EnterpriseCertificationEntity entity = loadById(id);

    if (!STATUS_PENDING.equals(entity.status)) {
      throw new BizException("仅待审核的认证申请可以处理");
    }

    String status = normalizeStatus(request.status());
    if (!STATUS_APPROVED.equals(status) && !STATUS_REJECTED.equals(status)) {
      throw new BizException("审核结果仅支持 APPROVED 或 REJECTED");
    }
    if (STATUS_REJECTED.equals(status) && !StringUtils.hasText(request.rejectReason())) {
      throw new BizException("驳回认证时必须填写原因");
    }

    entity.status = status;
    entity.rejectReason = STATUS_REJECTED.equals(status) ? request.rejectReason().trim() : null;
    entity.reviewedBy = reviewerId;
    entity.reviewedAt = OffsetDateTime.now();
    updateById(entity);

    TenantEntity tenant;
    if (STATUS_APPROVED.equals(status)) {
      if (entity.tenantId == null) {
        // 如果该申请属于待绑定租户的用户，审核通过时自动为其创建企业与初始化钱包！
        tenant = new TenantEntity();
        tenant.name = entity.companyName;
        tenant.contactName = entity.legalRepresentative;
        tenant.status = "ACTIVE";
        tenant.deleted = 0;
        tenant.createdAt = OffsetDateTime.now();
        tenant.updatedAt = OffsetDateTime.now();
        tenantMapper.insert(tenant);

        entity.tenantId = tenant.id;
        updateById(entity);

        // 自动将提交人的 tenantId 关联至新企业
        if (entity.submittedBy != null) {
          SysUserEntity submitter = sysUserMapper.selectById(entity.submittedBy);
          if (submitter != null) {
            submitter.tenantId = tenant.id;
            sysUserMapper.updateById(submitter);
          }
        }

        // 初始化钱包
        TenantWalletEntity wallet = new TenantWalletEntity();
        wallet.tenantId = tenant.id;
        wallet.balance = BigDecimal.ZERO;
        wallet.frozenBalance = BigDecimal.ZERO;
        wallet.currency = "CNY";
        wallet.totalIncome = BigDecimal.ZERO;
        wallet.totalExpense = BigDecimal.ZERO;
        wallet.createdAt = OffsetDateTime.now();
        wallet.updatedAt = OffsetDateTime.now();
        tenantWalletMapper.insert(wallet);
      } else {
        tenant = loadTenant(entity.tenantId);
        tenant.name = entity.companyName;
        tenant.updatedAt = OffsetDateTime.now();
        tenantMapper.updateById(tenant);
      }
    } else {
      tenant = entity.tenantId != null ? tenantMapper.selectById(entity.tenantId) : null;
    }

    String tenantName = tenant != null ? tenant.name : entity.companyName;
    FileRecordEntity file = entity.licenseFileId == null
        ? null
        : fileRecordMapper.selectById(entity.licenseFileId);
    return EnterpriseCertificationResponse.from(entity, file, tenantName);
  }

  @Transactional
  public EnterpriseCertificationResponse promoteSubmitter(String id) {
    tenantGuard.requirePlatformAdmin();
    EnterpriseCertificationEntity entity = loadById(id);

    if (!STATUS_APPROVED.equals(entity.status)) {
      throw new BizException("仅已通过的认证申请可以提升为管理员");
    }
    if (entity.submittedBy == null) {
      throw new BizException("该认证申请缺少提交人信息，无法提升");
    }

    SysUserEntity user = sysUserMapper.selectById(entity.submittedBy);
    if (user == null || Integer.valueOf(1).equals(user.deleted)) {
      throw new BizException("提交人账号不存在，无法提升");
    }

    String currentRole = user.role == null ? "" : user.role.trim().toUpperCase(Locale.ROOT);
    if ("TENANT_ADMIN".equals(currentRole)) {
      throw new BizException("该用户已是租户管理员，无需重复提升");
    }

    user.role = "TENANT_ADMIN";
    sysUserMapper.updateById(user);

    TenantEntity tenant = entity.tenantId != null ? tenantMapper.selectById(entity.tenantId) : null;
    String tenantName = tenant != null ? tenant.name : entity.companyName;
    FileRecordEntity file = entity.licenseFileId == null
        ? null
        : fileRecordMapper.selectById(entity.licenseFileId);
    return EnterpriseCertificationResponse.from(
        entity, file, tenantName, user.username, user.role
    );
  }

  private EnterpriseCertificationEntity getByTenantId(Long tenantId) {
    return getOne(new LambdaQueryWrapper<EnterpriseCertificationEntity>()
        .eq(EnterpriseCertificationEntity::getTenantId, tenantId)
        .eq(EnterpriseCertificationEntity::getDeleted, 0)
        .last("LIMIT 1"));
  }

  private EnterpriseCertificationEntity getBySubmittedBy(Long userId) {
    return getOne(new LambdaQueryWrapper<EnterpriseCertificationEntity>()
        .eq(EnterpriseCertificationEntity::getSubmittedBy, userId)
        .eq(EnterpriseCertificationEntity::getDeleted, 0)
        .last("LIMIT 1"));
  }

  private EnterpriseCertificationEntity loadById(String id) {
    Long certificationId;
    try {
      certificationId = Long.valueOf(id);
    } catch (NumberFormatException ex) {
      throw new BizException("认证记录ID格式不正确");
    }

    EnterpriseCertificationEntity entity = getOne(
        new LambdaQueryWrapper<EnterpriseCertificationEntity>()
            .eq(EnterpriseCertificationEntity::getId, certificationId)
            .eq(EnterpriseCertificationEntity::getDeleted, 0)
    );
    if (entity == null) {
      throw new BizException("认证申请不存在");
    }
    return entity;
  }

  private FileRecordEntity validateLicenseFile(Long tenantId, Long userId, Long fileId) {
    FileRecordEntity file = fileRecordMapper.selectById(fileId);
    if (file == null
        || Integer.valueOf(1).equals(file.deleted)
        || (tenantId != null && !tenantId.equals(file.tenantId) && !userId.equals(file.createdBy))
        || !LICENSE_FILE_TYPES.contains(String.valueOf(file.fileType).toLowerCase(Locale.ROOT))) {
      throw new BizException("营业执照文件不存在或格式不支持");
    }
    return file;
  }

  private TenantEntity loadTenant(Long tenantId) {
    TenantEntity tenant = tenantMapper.selectById(tenantId);
    if (tenant == null || Integer.valueOf(1).equals(tenant.deleted)) {
      throw new BizException("企业空间不存在");
    }
    return tenant;
  }

  private EnterpriseCertificationResponse toResponse(
      EnterpriseCertificationEntity entity,
      TenantEntity tenant
  ) {
    FileRecordEntity file = entity.licenseFileId == null
        ? null
        : fileRecordMapper.selectById(entity.licenseFileId);
    return EnterpriseCertificationResponse.from(entity, file, tenant.name);
  }

  private String normalizeStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return "";
    }
    return status.trim().toUpperCase(Locale.ROOT);
  }

  private String normalizeNullable(String value) {
    return StringUtils.hasText(value) ? value.trim() : null;
  }
}
