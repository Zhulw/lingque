package com.lingque.geo.auth;

public class UserContext {
  private static final ThreadLocal<Long> userIdHolder = new ThreadLocal<>();
  private static final ThreadLocal<Long> tenantIdHolder = new ThreadLocal<>();
  private static final ThreadLocal<String> roleHolder = new ThreadLocal<>();
  private static final ThreadLocal<String> usernameHolder = new ThreadLocal<>();

  public static void setUserId(Long userId) {
    userIdHolder.set(userId);
  }

  public static Long getUserId() {
    return userIdHolder.get();
  }

  public static void setTenantId(Long tenantId) {
    tenantIdHolder.set(tenantId);
  }

  public static Long getTenantId() {
    return tenantIdHolder.get();
  }

  public static void setRole(String role) {
    roleHolder.set(role);
  }

  public static String getRole() {
    return roleHolder.get();
  }

  public static void setUsername(String username) {
    usernameHolder.set(username);
  }

  public static String getUsername() {
    return usernameHolder.get();
  }

  public static void clear() {
    userIdHolder.remove();
    tenantIdHolder.remove();
    roleHolder.remove();
    usernameHolder.remove();
  }
}
