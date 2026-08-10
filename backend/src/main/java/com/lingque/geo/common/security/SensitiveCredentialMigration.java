package com.lingque.geo.common.security;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Encrypts legacy plaintext integration credentials after a deployment upgrade. */
@Component
public class SensitiveCredentialMigration implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(SensitiveCredentialMigration.class);
  private final JdbcTemplate jdbcTemplate;
  private final SecretEncryptionService encryption;

  public SensitiveCredentialMigration(JdbcTemplate jdbcTemplate, SecretEncryptionService encryption) {
    this.jdbcTemplate = jdbcTemplate;
    this.encryption = encryption;
  }

  @Override
  public void run(ApplicationArguments args) {
    migrate("sso_config", "client_secret");
    migrate("supplier", "api_key");
    migrate("supplier", "api_secret");
  }

  private void migrate(String table, String column) {
    try {
      List<Map<String, Object>> rows = jdbcTemplate.queryForList(
          "SELECT id, " + column + " AS secret_value FROM " + table +
              " WHERE " + column + " IS NOT NULL AND " + column + " <> '' AND " + column + " NOT LIKE 'enc:v1:%'");
      for (Map<String, Object> row : rows) {
        String value = String.valueOf(row.get("secret_value"));
        jdbcTemplate.update("UPDATE " + table + " SET " + column + " = ? WHERE id = ?",
            encryption.encrypt(value), row.get("id"));
      }
      if (!rows.isEmpty()) log.info("Encrypted {} legacy credential values in {}", rows.size(), table);
    } catch (RuntimeException ex) {
      log.warn("Credential migration skipped for {}.{}: {}", table, column, ex.getMessage());
    }
  }
}
