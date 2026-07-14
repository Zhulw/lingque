package com.lingque.geo.media;

public enum MediaCategory {
  PAID_OFFICIAL("付费官媒"),
  THIRD_PARTY("第三方媒体"),
  COMMERCIAL("商业媒体"),
  SELF_MEDIA("自媒体平台");

  private final String label;

  MediaCategory(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }

  public static MediaCategory safeValueOf(String name) {
    if (name == null) {
      return null;
    }
    try {
      return valueOf(name);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }
}
