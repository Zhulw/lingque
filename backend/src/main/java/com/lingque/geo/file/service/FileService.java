package com.lingque.geo.file.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.file.dto.FileResponse;
import com.lingque.geo.file.entity.FileRecordEntity;
import com.lingque.geo.file.mapper.FileRecordMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileService extends ServiceImpl<FileRecordMapper, FileRecordEntity> {

  private static final long MAX_FILE_SIZE_BYTES = 20L * 1024 * 1024;

  private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
      "jpg", "jpeg", "png", "webp", "gif",
      "pdf", "txt", "md", "csv",
      "doc", "docx", "xls", "xlsx", "ppt", "pptx"
  );

  @Value("${lingque.storage.local-root}")
  private String localRoot;

  private final TenantGuard tenantGuard;

  public FileService(TenantGuard tenantGuard) {
    this.tenantGuard = tenantGuard;
  }

  public FileResponse upload(MultipartFile file) {
    Long tenantId = tenantGuard.requireTenantId();
    Long userId = tenantGuard.requireUserId();

    validateFile(file);

    String originalFilename = cleanOriginalFilename(file.getOriginalFilename());
    String fileType = getFileExtension(originalFilename);
    String fileName = UUID.randomUUID() + "." + fileType;

    Path tenantRoot = Paths.get(localRoot, String.valueOf(tenantId)).normalize();
    try {
      Files.createDirectories(tenantRoot);

      Path filePath = tenantRoot.resolve(fileName).normalize();
      assertPathInTenantRoot(filePath, tenantRoot);

      Files.write(filePath, file.getBytes());

      FileRecordEntity entity = new FileRecordEntity();
      entity.tenantId = tenantId;
      entity.fileName = fileName;
      entity.originalName = originalFilename;
      entity.filePath = filePath.toString();
      entity.fileUrl = null;
      entity.fileSize = file.getSize();
      entity.fileType = fileType;
      entity.mimeType = file.getContentType();
      entity.storageType = "local";
      entity.createdBy = userId;
      entity.deleted = 0;

      save(entity);

      entity.fileUrl = "/api/v1/files/" + entity.id + "/download";
      updateById(entity);

      return FileResponse.from(entity);
    } catch (IOException e) {
      throw new BizException("文件上传失败: " + e.getMessage());
    }
  }

  public FileResponse getById(String id) {
    return FileResponse.from(loadForCurrentTenant(id));
  }

  public DownloadFile getDownloadFileById(String id) {
    FileRecordEntity entity = loadForCurrentTenant(id);
    return buildDownloadFile(entity);
  }

  public DownloadFile getDownloadFileByFileName(String fileName) {
    Long tenantId = tenantGuard.requireTenantId();

    if (!StringUtils.hasText(fileName)) {
      throw new BizException("文件名不能为空");
    }

    String cleanedFileName = fileName.trim();
    if (cleanedFileName.contains("/") || cleanedFileName.contains("\\") || cleanedFileName.contains("..")) {
      throw new BizException("文件名不合法");
    }

    FileRecordEntity entity = getOne(new LambdaQueryWrapper<FileRecordEntity>()
        .eq(FileRecordEntity::getTenantId, tenantId)
        .eq(FileRecordEntity::getFileName, cleanedFileName)
        .eq(FileRecordEntity::getDeleted, 0));

    if (entity == null) {
      throw new BizException("文件不存在");
    }

    return buildDownloadFile(entity);
  }

  public PageResponse<FileResponse> page(long pageNo, long pageSize, String fileType) {
    Long tenantId = tenantGuard.requireTenantId();

    LambdaQueryWrapper<FileRecordEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(FileRecordEntity::getTenantId, tenantId);
    wrapper.eq(FileRecordEntity::getDeleted, 0);

    if (StringUtils.hasText(fileType)) {
      wrapper.eq(FileRecordEntity::getFileType, fileType.trim().toLowerCase());
    }

    wrapper.orderByDesc(FileRecordEntity::getCreatedAt);

    Page<FileRecordEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<FileResponse> records = resultPage.getRecords()
        .stream()
        .map(FileResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public void delete(String id) {
    FileRecordEntity entity = loadForCurrentTenant(id);

    try {
      Files.deleteIfExists(Paths.get(entity.filePath).normalize());
    } catch (IOException ignored) {
      // 文件删除失败不影响数据库逻辑删除，后续可通过清理任务处理孤儿文件。
    }

    entity.deleted = 1;
    updateById(entity);
  }

  private FileRecordEntity loadForCurrentTenant(String id) {
    Long fileId = parseRequiredLong(id);
    Long tenantId = tenantGuard.requireTenantId();

    FileRecordEntity entity = getOne(new LambdaQueryWrapper<FileRecordEntity>()
        .eq(FileRecordEntity::getId, fileId)
        .eq(FileRecordEntity::getTenantId, tenantId)
        .eq(FileRecordEntity::getDeleted, 0));

    if (entity == null) {
      throw new BizException("文件不存在");
    }

    return entity;
  }

  private DownloadFile buildDownloadFile(FileRecordEntity entity) {
    Long tenantId = tenantGuard.requireTenantId();

    Path tenantRoot = Paths.get(localRoot, String.valueOf(tenantId)).normalize();
    Path filePath = Paths.get(entity.filePath).normalize();

    assertPathInTenantRoot(filePath, tenantRoot);

    if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
      throw new BizException("文件不存在");
    }

    return new DownloadFile(
        filePath,
        entity.fileName,
        entity.originalName,
        entity.mimeType
    );
  }

  private void validateFile(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new BizException("上传文件不能为空");
    }

    if (file.getSize() <= 0) {
      throw new BizException("文件大小不合法");
    }

    if (file.getSize() > MAX_FILE_SIZE_BYTES) {
      throw new BizException("文件不能超过20MB");
    }

    String originalFilename = cleanOriginalFilename(file.getOriginalFilename());
    String extension = getFileExtension(originalFilename);

    if (!StringUtils.hasText(extension)) {
      throw new BizException("文件类型不能为空");
    }

    if (!ALLOWED_EXTENSIONS.contains(extension)) {
      throw new BizException("暂不支持该文件类型");
    }
  }

  private void assertPathInTenantRoot(Path filePath, Path tenantRoot) {
    if (!filePath.normalize().startsWith(tenantRoot.normalize())) {
      throw new BizException("文件路径不合法");
    }
  }

  private Long parseRequiredLong(String id) {
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("文件ID格式不正确");
    }
  }

  private String cleanOriginalFilename(String originalFilename) {
    if (!StringUtils.hasText(originalFilename)) {
      return "unnamed";
    }

    String normalized = Normalizer.normalize(originalFilename.trim(), Normalizer.Form.NFKC);
    normalized = normalized.replace("\\", "_").replace("/", "_");

    if (normalized.contains("..")) {
      normalized = normalized.replace("..", "_");
    }

    if (normalized.length() > 180) {
      normalized = normalized.substring(normalized.length() - 180);
    }

    return normalized;
  }

  private String getFileExtension(String filename) {
    if (!StringUtils.hasText(filename) || !filename.contains(".")) {
      return "";
    }
    return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
  }

  public record DownloadFile(
      Path path,
      String fileName,
      String originalName,
      String mimeType
  ) {
  }
}
