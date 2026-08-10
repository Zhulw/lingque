package com.lingque.geo.common.health;

import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("uploadStorage")
public class UploadStorageHealthIndicator implements HealthIndicator {
  private static final long MIN_FREE_BYTES = 512L * 1024 * 1024;

  @Value("${lingque.storage.local-root}")
  private String localRoot;

  @Override
  public Health health() {
    try {
      Path root = Paths.get(localRoot).toAbsolutePath().normalize();
      Files.createDirectories(root);
      if (!Files.isDirectory(root) || !Files.isWritable(root)) {
        return Health.down().withDetail("reason", "upload directory is not writable").build();
      }
      FileStore store = Files.getFileStore(root);
      long free = store.getUsableSpace();
      Health.Builder result = free >= MIN_FREE_BYTES ? Health.up() : Health.down();
      return result.withDetail("freeBytes", free).withDetail("minimumFreeBytes", MIN_FREE_BYTES).build();
    } catch (Exception error) {
      return Health.down(error).build();
    }
  }
}
