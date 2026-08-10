package com.lingque.geo.common.security;

import jakarta.annotation.PostConstruct;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DocumentParserSecurityConfig {
  @PostConstruct
  void hardenOfficeParsers() {
    ZipSecureFile.setMinInflateRatio(0.02d);
    ZipSecureFile.setMaxEntrySize(50L * 1024 * 1024);
    ZipSecureFile.setMaxTextSize(20L * 1024 * 1024);
  }
}
