package com.lingque.geo.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.subscription.entity.TenantWalletEntity;
import com.lingque.geo.subscription.mapper.TenantWalletMapper;
import com.lingque.geo.tenant.entity.TenantEntity;
import com.lingque.geo.tenant.mapper.TenantMapper;
import com.lingque.geo.user.dto.*;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class SysUserService extends ServiceImpl<SysUserMapper, SysUserEntity> {

  private final PasswordEncoder passwordEncoder;
  private final TenantGuard tenantGuard;
  private final TenantMapper tenantMapper;
  private final TenantWalletMapper tenantWalletMapper;

  public SysUserService(
      PasswordEncoder passwordEncoder,
      TenantGuard tenantGuard,
      TenantMapper tenantMapper,
      TenantWalletMapper tenantWalletMapper
  ) {
    this.passwordEncoder = passwordEncoder;
    this.tenantGuard = tenantGuard;
    this.tenantMapper = tenantMapper;
    this.tenantWalletMapper = tenantWalletMapper;
  }

  public LoginResponse login(LoginRequest request) {
    String username = request.username() == null ? "" : request.username().trim();
    String password = request.password() == null ? "" : request.password().trim();

    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getUsername, username);
    wrapper.eq(SysUserEntity::getDeleted, 0);
    SysUserEntity user = getOne(wrapper);

    if (user == null) {
      throw new BizException("用户不存在");
    }

    if (!"ACTIVE".equalsIgnoreCase(user.status)) {
      throw new BizException("用户已被禁用");
    }

    if (!passwordEncoder.matches(password, user.passwordHash) && !passwordEncoder.matches(request.password(), user.passwordHash)) {
      throw new BizException("密码错误");
    }

    // 租户成员必须绑定有效企业空间才能建立完整的会话上下文。
    // 过去这里仍会签发 JWT，随后 JWT 过滤器因 tenant_id 为空拒绝解析，
    // 前端收到 /auth/me 的 401 后就会表现为“登录后立即退出”。
    if (!"PLATFORM_ADMIN".equals(normalizeTenantRole(user.role)) && user.tenantId == null) {
      throw new BizException(409, "账号尚未绑定企业空间，请联系平台管理员完成租户绑定");
    }
    if (!"PLATFORM_ADMIN".equals(normalizeTenantRole(user.role)) && user.tenantId != null) {
      TenantEntity tenant = tenantMapper.selectById(user.tenantId);
      if (tenant == null || Integer.valueOf(1).equals(tenant.deleted)
          || !"ACTIVE".equalsIgnoreCase(tenant.status)) {
        throw new BizException(409, "所属企业空间已停用，请联系平台管理员处理");
      }
    }

    user.lastLoginAt = OffsetDateTime.now();
    updateById(user);

    return new LoginResponse(
        null,
        UserResponse.from(user)
    );
  }

  @Transactional
  public boolean provisionPlatformAdmin(String username, String password, String realName) {
    String normalizedUsername = username == null ? "" : username.trim();
    if (!StringUtils.hasText(normalizedUsername)) {
      throw new IllegalStateException("平台管理员初始账号不能为空");
    }
    if (!StringUtils.hasText(password) || password.length() < 12) {
      throw new IllegalStateException("平台管理员初始密码不能少于 12 位");
    }

    SysUserEntity existing = getByUsername(normalizedUsername);
    if (existing != null) {
      String role = String.valueOf(existing.role).trim().toUpperCase(Locale.ROOT);
      if (!"PLATFORM_ADMIN".equals(role)) {
        throw new IllegalStateException("平台管理员账号名已被其他角色占用");
      }
      return false;
    }

    SysUserEntity entity = new SysUserEntity();
    entity.tenantId = null;
    entity.username = normalizedUsername;
    entity.passwordHash = passwordEncoder.encode(password);
    entity.realName = StringUtils.hasText(realName) ? realName.trim() : "平台审核管理员";
    entity.role = "PLATFORM_ADMIN";
    entity.status = "ACTIVE";
    entity.deleted = 0;
    save(entity);
    return true;
  }

  @Transactional
  public UserResponse create(UserCreateRequest request) {
    String username = request.username() == null ? "" : request.username().trim();
    String password = request.password() == null ? "" : request.password().trim();
    String email = StringUtils.hasText(request.email()) ? request.email().trim() : null;
    String phone = StringUtils.hasText(request.phone()) ? request.phone().trim() : null;
    String realName = StringUtils.hasText(request.realName()) ? request.realName().trim() : null;

    if (!StringUtils.hasText(username)) {
      throw new BizException("用户名不能为空");
    }
    if (!StringUtils.hasText(password) || password.length() < 6) {
      throw new BizException("密码不能为空且不能少于 6 位");
    }

    String normalizedRole = normalizeTenantRole(request.role());
    if ("PLATFORM_ADMIN".equals(normalizedRole)) {
      tenantGuard.requirePlatformAdmin();
    }

    Long tenantId;
    if ("PLATFORM_ADMIN".equals(normalizedRole)) {
      // 超级管理员账号所属租户可为空，也可显式指定
      tenantId = request.tenantId();
    } else if (tenantGuard.isPlatformAdmin()) {
      // 平台管理员在创建成员/租户管理员时：
      // 必须显式指定所属租户，避免创建出无法建立会话的账号。
      if (request.tenantId() != null) {
        tenantId = request.tenantId();
      } else {
        throw new BizException("普通成员或租户管理员必须选择所属企业空间");
      }
    } else {
      tenantId = tenantGuard.requireTenantId();
    }

    // 1. 用户名重复检查
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getUsername, username);
    wrapper.eq(SysUserEntity::getDeleted, 0);
    if (count(wrapper) > 0) {
      throw new BizException("用户名已存在");
    }

    // 2. 邮箱重复检查（若填写了邮箱）
    if (email != null) {
      LambdaQueryWrapper<SysUserEntity> emailWrapper = new LambdaQueryWrapper<>();
      emailWrapper.eq(SysUserEntity::getEmail, email);
      emailWrapper.eq(SysUserEntity::getDeleted, 0);
      if (count(emailWrapper) > 0) {
        throw new BizException("该邮箱已被其他账号绑定");
      }
    }

    if (tenantId != null) {
      TenantEntity selectedTenant = tenantMapper.selectById(tenantId);
      if (selectedTenant != null && (Integer.valueOf(1).equals(selectedTenant.deleted)
          || !"ACTIVE".equalsIgnoreCase(selectedTenant.status))) {
        throw new BizException("所选企业空间不存在或已停用");
      }
    }

    SysUserEntity entity = new SysUserEntity();
    entity.tenantId = tenantId;
    entity.username = username;
    entity.email = email;
    entity.phone = phone;
    entity.passwordHash = passwordEncoder.encode(password);
    entity.realName = realName;
    entity.role = normalizedRole;
    entity.status = "ACTIVE";
    entity.deleted = 0;

    save(entity);

    // 自动初始化企业实体与钱包，防止主流程报企业或钱包不存在错误
    if (tenantId != null) {
      if (tenantMapper.selectById(tenantId) == null) {
        TenantEntity tenant = new TenantEntity();
        tenant.id = tenantId;
        tenant.name = StringUtils.hasText(request.realName()) ? request.realName() + "的企业" : request.username() + "的企业";
        tenant.shortName = request.username();
        tenant.contactName = request.realName();
        tenant.contactEmail = request.email();
        tenant.contactPhone = request.phone();
        tenant.status = "ACTIVE";
        tenant.deleted = 0;
        tenant.createdAt = OffsetDateTime.now();
        tenant.updatedAt = OffsetDateTime.now();
        tenantMapper.insert(tenant);
      }

      LambdaQueryWrapper<TenantWalletEntity> walletWrapper = new LambdaQueryWrapper<>();
      walletWrapper.eq(TenantWalletEntity::getTenantId, tenantId);
      if (tenantWalletMapper.selectCount(walletWrapper) == 0) {
        TenantWalletEntity wallet = new TenantWalletEntity();
        wallet.tenantId = tenantId;
        wallet.balance = BigDecimal.ZERO;
        wallet.frozenBalance = BigDecimal.ZERO;
        wallet.currency = "CNY";
        wallet.totalIncome = BigDecimal.ZERO;
        wallet.totalExpense = BigDecimal.ZERO;
        wallet.createdAt = OffsetDateTime.now();
        wallet.updatedAt = OffsetDateTime.now();
        tenantWalletMapper.insert(wallet);
      }
    }

    return UserResponse.from(entity);
  }

  public UserResponse getById(String id) {
    SysUserEntity entity = loadForCurrentTenant(id);
    return UserResponse.from(entity);
  }

  public PageResponse<UserResponse> page(long pageNo, long pageSize, String keyword) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getDeleted, 0);

    if (tenantGuard.isPlatformAdmin()) {
      // 平台管理员：可查询全平台所有用户
    } else {
      Long tenantId = tenantGuard.requireTenantId();
      wrapper.eq(SysUserEntity::getTenantId, tenantId);
    }

    if (StringUtils.hasText(keyword)) {
      wrapper.and(w -> w
          .like(SysUserEntity::getUsername, keyword)
          .or()
          .like(SysUserEntity::getRealName, keyword)
          .or()
          .like(SysUserEntity::getEmail, keyword)
      );
    }

    wrapper.orderByDesc(SysUserEntity::getCreatedAt);

    Page<SysUserEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<UserResponse> records = resultPage.getRecords()
        .stream()
        .map(UserResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public UserResponse update(String id, UserUpdateRequest request) {
    SysUserEntity entity = loadForCurrentTenant(id);

    String nextRole = StringUtils.hasText(request.role())
        ? normalizeTenantRole(request.role())
        : normalizeTenantRole(entity.role);

    if (request.tenantId() != null) {
      tenantGuard.requirePlatformAdmin();
      TenantEntity tenant = tenantMapper.selectById(request.tenantId());
      if (tenant == null || Integer.valueOf(1).equals(tenant.deleted)
          || !"ACTIVE".equalsIgnoreCase(tenant.status)) {
        throw new BizException("所选企业空间不存在或已停用");
      }
      entity.tenantId = request.tenantId();
    }

    if (!"PLATFORM_ADMIN".equals(nextRole) && entity.tenantId == null) {
      throw new BizException("普通成员或租户管理员必须绑定企业空间后才能启用");
    }

    if (StringUtils.hasText(request.email())) {
      entity.email = request.email();
    }
    if (StringUtils.hasText(request.phone())) {
      entity.phone = request.phone();
    }
    if (StringUtils.hasText(request.realName())) {
      entity.realName = request.realName();
    }
    entity.role = nextRole;
    if (StringUtils.hasText(request.status())) {
      entity.status = normalizeStatus(request.status());
    }

    updateById(entity);
    return UserResponse.from(entity);
  }

  public void resetPassword(String id, String newPassword) {
    if (!StringUtils.hasText(newPassword) || newPassword.length() < 6) {
      throw new BizException("新密码长度不能少于6位");
    }
    SysUserEntity entity = loadForCurrentTenant(id);
    entity.passwordHash = passwordEncoder.encode(newPassword.trim());
    updateById(entity);
  }

  /**
   * 当前用户自助修改个人资料（姓名/邮箱/手机号）。
   * 仅允许修改本人字段，不涉及角色与状态，保证普通成员也可在设置中心维护自己的资料。
   */
  @Transactional
  public UserResponse updateSelfProfile(Long userId, String realName, String email, String phone) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getId, userId);
    wrapper.eq(SysUserEntity::getDeleted, 0);
    SysUserEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("用户不存在");
    }

    String normalizedEmail = StringUtils.hasText(email) ? email.trim() : null;
    String normalizedPhone = StringUtils.hasText(phone) ? phone.trim() : null;
    String normalizedRealName = StringUtils.hasText(realName) ? realName.trim() : null;

    if (normalizedEmail != null) {
      LambdaQueryWrapper<SysUserEntity> emailWrapper = new LambdaQueryWrapper<>();
      emailWrapper.eq(SysUserEntity::getEmail, normalizedEmail);
      emailWrapper.eq(SysUserEntity::getDeleted, 0);
      emailWrapper.ne(SysUserEntity::getId, userId);
      if (count(emailWrapper) > 0) {
        throw new BizException("该邮箱已被其他账号绑定");
      }
    }

    entity.realName = normalizedRealName;
    entity.email = normalizedEmail;
    entity.phone = normalizedPhone;
    updateById(entity);
    return UserResponse.from(entity);
  }

  /**
   * 当前用户自助修改密码：校验原密码后更新。
   */
  public void changePassword(Long userId, String oldPassword, String newPassword) {
    if (!StringUtils.hasText(newPassword) || newPassword.trim().length() < 6) {
      throw new BizException("新密码长度不能少于6位");
    }
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getId, userId);
    wrapper.eq(SysUserEntity::getDeleted, 0);
    SysUserEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("用户不存在");
    }
    if (!passwordEncoder.matches(oldPassword, entity.passwordHash)) {
      throw new BizException("原密码错误");
    }
    entity.passwordHash = passwordEncoder.encode(newPassword.trim());
    updateById(entity);
  }

  public UserResponse promoteToTenantAdmin(String id) {
    SysUserEntity entity = loadForCurrentTenant(id);
    if ("PLATFORM_ADMIN".equals(entity.role)) {
      throw new BizException("超级管理员角色无需提升为租户管理员");
    }
    if ("TENANT_ADMIN".equals(entity.role)) {
      throw new BizException("该用户已经是租户管理员");
    }
    entity.role = "TENANT_ADMIN";
    updateById(entity);
    return UserResponse.from(entity);
  }

  public UserResponse demoteToTenantMember(String id) {
    SysUserEntity entity = loadForCurrentTenant(id);
    if ("PLATFORM_ADMIN".equals(entity.role)) {
      throw new BizException("无法降级超级管理员角色");
    }
    if ("TENANT_MEMBER".equals(entity.role)) {
      throw new BizException("该用户已经是普通成员");
    }
    entity.role = "TENANT_MEMBER";
    updateById(entity);
    return UserResponse.from(entity);
  }

  public void delete(String id) {
    Long currentUserId = tenantGuard.requireUserId();
    SysUserEntity entity = loadForCurrentTenant(id);

    if (currentUserId.equals(entity.id)) {
      throw new BizException("不能删除当前登录用户");
    }

    removeById(entity.id);
  }

  public SysUserEntity getByUsername(String username) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getUsername, username);
    wrapper.eq(SysUserEntity::getDeleted, 0);
    return getOne(wrapper);
  }

  public UserResponse getCurrentUser(Long userId) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getId, userId);
    wrapper.eq(SysUserEntity::getDeleted, 0);
    SysUserEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("用户不存在");
    }
    return UserResponse.from(entity);
  }

  /**
   * 平台管理员用户数据统计（全量）
   */
  public UserStatsResponse stats() {
    tenantGuard.requirePlatformAdmin();

    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getDeleted, 0);

    long totalUsers = count(wrapper);
    long activeCount = count(wrapper.clone().eq(SysUserEntity::getStatus, "ACTIVE"));
    long disabledCount = count(wrapper.clone().eq(SysUserEntity::getStatus, "DISABLED"));

    // 统计独立租户数量（非空的 tenantId）
    long tenantCount = baseMapper.countDistinctTenants();

    return new UserStatsResponse(totalUsers, activeCount, disabledCount, tenantCount);
  }

  private SysUserEntity loadForCurrentTenant(String id) {
    Long userId = parseUserId(id);

    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getId, userId);
    wrapper.eq(SysUserEntity::getDeleted, 0);

    if (!tenantGuard.isPlatformAdmin()) {
      Long tenantId = tenantGuard.requireTenantId();
      wrapper.eq(SysUserEntity::getTenantId, tenantId);
    }

    SysUserEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("用户不存在或无权访问");
    }

    return entity;
  }

  private Long parseUserId(String id) {
    try {
      return Long.parseLong(id);
    } catch (Exception e) {
      throw new BizException("无效的用户 ID");
    }
  }

  private String normalizeTenantRole(String role) {
    if (role == null || role.isBlank()) {
      return "TENANT_MEMBER";
    }
    String val = role.trim().toUpperCase(Locale.ROOT).replace('-', '_');
    if ("PLATFORM_ADMIN".equals(val) || "SUPER_ADMIN".equals(val) || "SYS_ADMIN".equals(val)) {
      return "PLATFORM_ADMIN";
    }
    if ("TENANT_MEMBER".equals(val) || "MEMBER".equals(val)) {
      return "TENANT_MEMBER";
    }
    return "TENANT_ADMIN";
  }

  private String normalizeStatus(String status) {
    if (status == null || status.isBlank()) {
      return "ACTIVE";
    }
    String val = status.trim().toUpperCase(Locale.ROOT);
    if ("DISABLED".equals(val) || "INACTIVE".equals(val)) {
      return "DISABLED";
    }
    return "ACTIVE";
  }
}
