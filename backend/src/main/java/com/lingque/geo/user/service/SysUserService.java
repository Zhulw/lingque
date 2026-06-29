package com.lingque.geo.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.user.dto.*;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysUserService extends ServiceImpl<SysUserMapper, SysUserEntity> {

  private final PasswordEncoder passwordEncoder;

  public SysUserService(PasswordEncoder passwordEncoder) {
    this.passwordEncoder = passwordEncoder;
  }

  public LoginResponse login(LoginRequest request) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getUsername, request.username());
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

  public UserResponse create(UserCreateRequest request) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getUsername, request.username());
    if (count(wrapper) > 0) {
      throw new BizException("用户名已存在");
    }

    SysUserEntity entity = new SysUserEntity();
    entity.tenantId = request.tenantId();
    entity.username = request.username();
    entity.email = request.email();
    entity.phone = request.phone();
    entity.passwordHash = passwordEncoder.encode(request.password());
    entity.realName = request.realName();
    entity.role = request.role();
    entity.status = "ACTIVE";
    entity.deleted = 0;

    save(entity);
    return UserResponse.from(entity);
  }

  public UserResponse getById(String id) {
    Long userId;
    try {
      userId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("用户ID格式不正确");
    }

    SysUserEntity entity = getById(userId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("用户不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权访问该用户");
    }

    return UserResponse.from(entity);
  }

  public PageResponse<UserResponse> page(long pageNo, long pageSize, String keyword) {
    LambdaQueryWrapper<SysUserEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserEntity::getDeleted, 0);

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null) {
      wrapper.eq(SysUserEntity::getTenantId, currentTenantId);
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
    Long userId;
    try {
      userId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("用户ID格式不正确");
    }

    SysUserEntity entity = getById(userId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("用户不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权修改该用户");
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
    if (StringUtils.hasText(request.role())) {
      entity.role = request.role();
    }
    if (StringUtils.hasText(request.status())) {
      entity.status = request.status().toUpperCase();
    }

    updateById(entity);
    return UserResponse.from(entity);
  }

  public void delete(String id) {
    Long userId;
    try {
      userId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("用户ID格式不正确");
    }

    SysUserEntity entity = getById(userId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("用户不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权删除该用户");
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
}
