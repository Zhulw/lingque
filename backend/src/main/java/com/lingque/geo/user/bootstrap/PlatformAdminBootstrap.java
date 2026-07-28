package com.lingque.geo.user.bootstrap;

import com.lingque.geo.user.service.SysUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class PlatformAdminBootstrap implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(PlatformAdminBootstrap.class);

  private final SysUserService userService;

  @Value("${lingque.platform-admin.username:${LINGQUE_PLATFORM_ADMIN_USERNAME:superadmin}}")
  private String username;

  @Value("${lingque.platform-admin.password:${LINGQUE_PLATFORM_ADMIN_PASSWORD:admin12345678}}")
  private String password;

  @Value("${lingque.platform-admin.real-name:${LINGQUE_PLATFORM_ADMIN_REAL_NAME:超级管理员}}")
  private String realName;

  public PlatformAdminBootstrap(SysUserService userService) {
    this.userService = userService;
  }

  @Override
  public void run(ApplicationArguments args) {
    boolean hasUsername = StringUtils.hasText(username);
    boolean hasPassword = StringUtils.hasText(password);

    if (!hasUsername && !hasPassword) {
      return;
    }
    if (!hasUsername || !hasPassword) {
      throw new IllegalStateException(
          "LINGQUE_PLATFORM_ADMIN_USERNAME 与 LINGQUE_PLATFORM_ADMIN_PASSWORD 必须同时配置"
      );
    }

    boolean created = userService.provisionPlatformAdmin(username, password, realName);
    if (created) {
      log.info("平台管理员账号已初始化：{}", username.trim());
    } else {
      log.info("平台管理员账号已存在，跳过初始化：{}", username.trim());
    }
  }
}
