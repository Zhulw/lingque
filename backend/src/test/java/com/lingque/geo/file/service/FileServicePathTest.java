package com.lingque.geo.file.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

class FileServicePathTest {

  @TempDir
  Path storageRoot;

  private FileService service;

  @BeforeEach
  void setUp() {
    service = new FileService(mock(TenantGuard.class), mock(JdbcTemplate.class));
    ReflectionTestUtils.setField(service, "localRoot", storageRoot.toString());
  }

  @Test
  void resolvesLegacyRelocatedPathInsideCurrentTenantRoot() throws Exception {
    Path tenantRoot = invokeTenantRoot("1");
    Files.createDirectories(tenantRoot);
    Path expected = tenantRoot.resolve("asset.png");
    Files.writeString(expected, "image");

    Path resolved = ReflectionTestUtils.invokeMethod(
        service,
        "resolveStoredPath",
        "/opt/lingque/uploads/1/asset.png",
        "asset.png",
        tenantRoot
    );

    assertEquals(expected.toAbsolutePath().normalize(), resolved);
  }

  @Test
  void rejectsRelocationWhenStoredBasenameDoesNotMatch() throws Exception {
    Path tenantRoot = invokeTenantRoot("1");
    Files.createDirectories(tenantRoot);
    Files.writeString(tenantRoot.resolve("asset.png"), "image");

    assertThrows(BizException.class, () -> ReflectionTestUtils.invokeMethod(
        service,
        "resolveStoredPath",
        "/opt/lingque/uploads/2/other.png",
        "asset.png",
        tenantRoot
    ));
  }

  @Test
  void rejectsTenantFolderTraversal() {
    assertThrows(BizException.class, () -> invokeTenantRoot("../outside"));
  }

  private Path invokeTenantRoot(String folderName) {
    return ReflectionTestUtils.invokeMethod(service, "resolveTenantRoot", folderName);
  }
}
