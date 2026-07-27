package com.lingque.geo.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.user.dto.*;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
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

  public SysUserService(PasswordEncoder passwordEncoder, TenantGuard tenantGuard) {
    this.passwordEncoder = passwordEncoder;
    this.tenantGuard = tenantGuard;
  }

  public LoginResponse login(LoginRequest request) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getUsername, request.username());
    wrapper.eq(SysUserEntity::getDeleted, 0);
    SysUserEntity user = getOne(wrapper);

    if (user == null) {
      throw new BizException("用户不存在");
    }

    if (!"ACTIVE".equalsIgnoreCase(user.status)) {
      throw new BizException("用户已被禁用");
    }

    if (!passwordEncoder.matches(request.password(), user.passwordHash)) {
      throw new BizException("密码错误");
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
      throw new IllegalStateException("平台管理员账号不能为空");
    }
    if (password == null || password.length() < 12) {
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

  public UserResponse create(UserCreateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();

    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getUsername, request.username());
    wrapper.eq(SysUserEntity::getDeleted, 0);
    if (count(wrapper) > 0) {
      throw new BizException("用户名已存在");
    }

    SysUserEntity entity = new SysUserEntity();
    entity.tenantId = tenantId;
    entity.username = request.username();
    entity.email = request.email();
    entity.phone = request.phone();
    entity.passwordHash = passwordEncoder.encode(request.password());
    entity.realName = request.realName();
    entity.role = normalizeTenantRole(request.role());
    entity.status = "ACTIVE";
    entity.deleted = 0;

    save(entity);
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

    if (StringUtils.hasText(request.email())) {
      entity.email = request.email();
    }
    if (StringUtils.hasText(request.phone())) {
      entity.phone = request.phone();
    }
    if (StringUtils.hasText(request.realName())) {
      entity.realName = request.realName();
    }
    if (StringUtils.hasText(request.role())) {
      entity.role = normalizeTenantRole(request.role());
    }
    if (StringUtils.hasText(request.status())) {
      entity.status = normalizeStatus(request.status());
    }

    updateById(entity);
    return UserResponse.from(entity);
  }

  public void delete(String id) {
    Long currentUserId = tenantGuard.requireUserId();
    SysUserEntity entity = loadForCurrentTenant(id);

    if (currentUserId.equals(entity.id)) {
      throw new BizException("不能删除当前登录用户");
    }

    entity.deleted = 1;
    updateById(entity);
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
      return Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("用户ID格式不正确");
    }
  }

  private String normalizeTenantRole(String role) {
    if (!StringUtils.hasText(role)) {
      return "TENANT_MEMBER";
    }

    String value = role.trim().toUpperCase();

    if ("CLIENT".equals(value) || "MEMBER".equals(value) || "TENANT_MEMBER".equals(value)) {
      return "TENANT_MEMBER";
    }

    if ("ADMIN".equals(value) || "TENANT_ADMIN".equals(value)) {
      return "TENANT_ADMIN";
    }

    throw new BizException("不允许创建或修改为该角色");
  }

  private String normalizeStatus(String status) {
    String value = status.trim().toUpperCase();

    if ("ACTIVE".equals(value)) {
      return "ACTIVE";
    }

    if ("DISABLED".equals(value) || "INACTIVE".equals(value)) {
      return "DISABLED";
    }

    throw new BizException("用户状态不合法");
  }
}
