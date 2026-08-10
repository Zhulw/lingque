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
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.util.Iterator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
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

  private static final Set<String> THUMBNAIL_EXTENSIONS = Set.of(
      "jpg", "jpeg", "png", "gif"
  );

  private static final int THUMBNAIL_MAX_SIZE = 360;
  private static final long MAX_IMAGE_PIXELS = 40_000_000L;

  @Value("${lingque.storage.local-root}")
  private String localRoot;

  private final TenantGuard tenantGuard;
  private final JdbcTemplate jdbcTemplate;

  public FileService(TenantGuard tenantGuard, JdbcTemplate jdbcTemplate) {
    this.tenantGuard = tenantGuard;
    this.jdbcTemplate = jdbcTemplate;
  }

  public FileResponse upload(MultipartFile file) {
    Long tenantId = tenantGuard.getTenantIdOrNull();
    Long userId = tenantGuard.requireUserId();

    validateFile(file);

    String originalFilename = cleanOriginalFilename(file.getOriginalFilename());
    String fileType = getFileExtension(originalFilename);
    String fileName = UUID.randomUUID() + "." + fileType;

    String folderName = tenantId != null ? String.valueOf(tenantId) : "user_" + userId;
    Path tenantRoot = resolveTenantRoot(folderName);
    try {
      Files.createDirectories(tenantRoot);

      Path filePath = tenantRoot.resolve(fileName).normalize();
      assertPathInTenantRoot(filePath, tenantRoot);

      try (var input = file.getInputStream()) {
        Files.copy(input, filePath, StandardCopyOption.REPLACE_EXISTING);
      }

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
      entity.thumbnailStatus = isThumbnailSupported(fileType) ? "pending" : "none";
      entity.createdBy = userId;
      entity.deleted = 0;

      save(entity);

      entity.fileUrl = "/api/v1/files/" + entity.id + "/download";
      updateById(entity);

      generateThumbnailIfNeeded(entity, filePath, tenantRoot);

      return FileResponse.from(entity);
    } catch (IOException e) {
      throw new BizException("文件上传失败: " + e.getMessage());
    }
  }

  public FileResponse getById(String id) {
    return FileResponse.from(loadForCurrentTenant(id));
  }

  /**
   * 保存由 AI 生成的图片（字节流），与上传共用同一套存储与缩略图逻辑。
   */
  public FileResponse storeImage(byte[] data, String originalName) {
    Long tenantId = tenantGuard.getTenantIdOrNull();
    Long userId = tenantGuard.requireUserId();

    if (data == null || data.length == 0) {
      throw new BizException("图片数据为空");
    }

    String cleanName = cleanOriginalFilename(originalName);
    String fileType = getFileExtension(cleanName);
    if (!StringUtils.hasText(fileType)) {
      fileType = "png";
      cleanName = cleanName + "." + fileType;
    }

    String fileName = UUID.randomUUID() + "." + fileType;
    String folderName = tenantId != null ? String.valueOf(tenantId) : "user_" + userId;
    Path tenantRoot = resolveTenantRoot(folderName);
    try {
      Files.createDirectories(tenantRoot);

      Path filePath = tenantRoot.resolve(fileName).normalize();
      assertPathInTenantRoot(filePath, tenantRoot);

      Files.write(filePath, data);

      FileRecordEntity entity = new FileRecordEntity();
      entity.tenantId = tenantId;
      entity.fileName = fileName;
      entity.originalName = cleanName;
      entity.filePath = filePath.toString();
      entity.fileUrl = null;
      entity.fileSize = (long) data.length;
      entity.fileType = fileType;
      entity.mimeType = "image/" + fileType;
      entity.storageType = "local";
      entity.thumbnailStatus = isThumbnailSupported(fileType) ? "pending" : "none";
      entity.createdBy = userId;
      entity.deleted = 0;

      save(entity);

      entity.fileUrl = "/api/v1/files/" + entity.id + "/download";
      updateById(entity);

      generateThumbnailIfNeeded(entity, filePath, tenantRoot);

      return FileResponse.from(entity);
    } catch (IOException e) {
      throw new BizException("图片保存失败: " + e.getMessage());
    }
  }

  public DownloadFile getDownloadFileById(String id) {
    FileRecordEntity entity = loadForCurrentTenant(id);
    return buildDownloadFile(entity);
  }

  public DownloadFile getDownloadFileForPlatformReview(String id, Long ownerTenantId) {
    tenantGuard.requirePlatformAdmin();
    Long fileId = parseRequiredLong(id);

    FileRecordEntity entity = getOne(new LambdaQueryWrapper<FileRecordEntity>()
        .eq(FileRecordEntity::getId, fileId)
        .eq(FileRecordEntity::getTenantId, ownerTenantId)
        .eq(FileRecordEntity::getDeleted, 0));
    if (entity == null) {
      throw new BizException("认证材料不存在");
    }

    return buildDownloadFile(entity, ownerTenantId);
  }

  public DownloadFile getThumbnailFileById(String id) {
    FileRecordEntity entity = loadForCurrentTenant(id);
    return buildThumbnailFile(entity);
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

    Long certificationReferenceCount = jdbcTemplate.queryForObject("""
        SELECT COUNT(*)
        FROM enterprise_certification
        WHERE license_file_id = ?
          AND deleted = 0
        """, Long.class, entity.id);
    if (certificationReferenceCount != null && certificationReferenceCount > 0) {
      throw new BizException("该文件已作为企业认证材料使用，不能删除");
    }

    try {
      String folderName = entity.tenantId != null
          ? String.valueOf(entity.tenantId)
          : (entity.createdBy != null ? "user_" + entity.createdBy : "global");
      Path tenantRoot = resolveTenantRoot(folderName);
      Files.deleteIfExists(resolveStoredPath(entity.filePath, entity.fileName, tenantRoot));
      if (StringUtils.hasText(entity.thumbnailPath)) {
        try {
          Files.deleteIfExists(resolveStoredPath(
              entity.thumbnailPath,
              entity.id + ".jpg",
              tenantRoot
          ));
        } catch (BizException ignored) {
          // Never follow an invalid legacy thumbnail path during deletion.
        }
      }
    } catch (IOException ignored) {
      // 文件删除失败不影响数据库逻辑删除，后续可通过清理任务处理孤儿文件。
    }

    removeById(entity);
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
    return buildDownloadFile(entity, tenantId);
  }

  private DownloadFile buildDownloadFile(FileRecordEntity entity, Long tenantId) {
    String folderName = tenantId != null ? String.valueOf(tenantId) : (entity.createdBy != null ? "user_" + entity.createdBy : "global");
    Path tenantRoot = resolveTenantRoot(folderName);
    Path filePath = resolveStoredPath(entity.filePath, entity.fileName, tenantRoot);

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

  private DownloadFile buildThumbnailFile(FileRecordEntity entity) {
    // 缩略图未生成成功或物理文件已丢失时，回退返回原图，避免缩略图端点 400 导致前端预览失败
    if (!"success".equals(entity.thumbnailStatus) || !StringUtils.hasText(entity.thumbnailPath)) {
      return buildDownloadFile(entity);
    }

    String folderName = entity.tenantId != null ? String.valueOf(entity.tenantId) : (entity.createdBy != null ? "user_" + entity.createdBy : "global");
    Path tenantRoot = resolveTenantRoot(folderName);
    Path thumbnailPath;
    try {
      thumbnailPath = resolveStoredPath(entity.thumbnailPath, entity.id + ".jpg", tenantRoot);
    } catch (BizException ignored) {
      return buildDownloadFile(entity);
    }

    if (!Files.exists(thumbnailPath) || !Files.isRegularFile(thumbnailPath)) {
      return buildDownloadFile(entity);
    }

    return new DownloadFile(
        thumbnailPath,
        "thumb-" + entity.fileName,
        "thumb-" + entity.originalName,
        "image/jpeg"
    );
  }

  private void generateThumbnailIfNeeded(FileRecordEntity entity, Path sourcePath, Path tenantRoot) {
    if (!isThumbnailSupported(entity.fileType)) {
      entity.thumbnailStatus = "none";
      updateById(entity);
      return;
    }

    try {
      entity.thumbnailStatus = "processing";
      updateById(entity);

      validateImageDimensions(sourcePath);
      BufferedImage source = ImageIO.read(sourcePath.toFile());
      if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
        throw new IOException("图片无法读取");
      }

      double scale = Math.min(
          1.0,
          Math.min(
              THUMBNAIL_MAX_SIZE / (double) source.getWidth(),
              THUMBNAIL_MAX_SIZE / (double) source.getHeight()
          )
      );

      int targetWidth = Math.max(1, (int) Math.round(source.getWidth() * scale));
      int targetHeight = Math.max(1, (int) Math.round(source.getHeight() * scale));

      BufferedImage target = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
      Graphics2D graphics = target.createGraphics();
      graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      graphics.fillRect(0, 0, targetWidth, targetHeight);
      graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
      graphics.dispose();

      Path thumbnailRoot = tenantRoot.resolve("thumbs").normalize();
      Files.createDirectories(thumbnailRoot);

      Path thumbnailPath = thumbnailRoot.resolve(entity.id + ".jpg").normalize();
      assertPathInTenantRoot(thumbnailPath, tenantRoot);

      ImageIO.write(target, "jpg", thumbnailPath.toFile());

      entity.thumbnailPath = thumbnailPath.toString();
      entity.thumbnailUrl = "/api/v1/files/" + entity.id + "/thumbnail";
      entity.thumbnailStatus = "success";
      entity.thumbnailWidth = targetWidth;
      entity.thumbnailHeight = targetHeight;
      entity.thumbnailSize = Files.size(thumbnailPath);
      updateById(entity);
    } catch (Exception ignored) {
      entity.thumbnailStatus = "failed";
      updateById(entity);
    }
  }

  private void validateImageDimensions(Path sourcePath) throws IOException {
    try (ImageInputStream input = ImageIO.createImageInputStream(sourcePath.toFile())) {
      Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) throw new IOException("图片格式无法识别");
      ImageReader reader = readers.next();
      try {
        reader.setInput(input, true, true);
        long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
        if (pixels <= 0 || pixels > MAX_IMAGE_PIXELS) throw new IOException("图片尺寸过大");
      } finally {
        reader.dispose();
      }
    }
  }

  private boolean isThumbnailSupported(String fileType) {
    return THUMBNAIL_EXTENSIONS.contains(String.valueOf(fileType).toLowerCase());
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
    if (!filePath.toAbsolutePath().normalize().startsWith(tenantRoot.toAbsolutePath().normalize())) {
      throw new BizException("文件路径不合法");
    }
  }

  /**
   * Always use an absolute storage root. Relative roots used to be persisted as
   * relative file paths, which made otherwise valid files fail the tenant
   * boundary check after the process was restarted from another directory.
   */
  private Path resolveTenantRoot(String folderName) {
    Path storageRoot = Paths.get(localRoot).toAbsolutePath().normalize();
    Path tenantRoot = storageRoot.resolve(folderName).normalize();
    assertPathInTenantRoot(tenantRoot, storageRoot);
    return tenantRoot;
  }

  /**
   * Resolve both current absolute paths and legacy relative/relocated records.
   * A relocated record is accepted only when its basename exactly matches the
   * server-generated filename and the expected file exists in this tenant's
   * current root. This preserves tenant isolation while allowing storage roots
   * to move between local Windows runs and Docker mounts.
   */
  private Path resolveStoredPath(String storedPath, String expectedFileName, Path tenantRoot) {
    if (!StringUtils.hasText(storedPath) || !StringUtils.hasText(expectedFileName)) {
      throw new BizException("文件路径不合法");
    }

    Path rawPath;
    try {
      rawPath = Paths.get(storedPath).normalize();
    } catch (RuntimeException exception) {
      throw new BizException("文件路径不合法");
    }

    Path absolutePath = rawPath.toAbsolutePath().normalize();
    if (absolutePath.startsWith(tenantRoot)
        && expectedFileName.equals(String.valueOf(absolutePath.getFileName()))) {
      return absolutePath;
    }

    Path relocatedPath = tenantRoot.resolve(expectedFileName).normalize();
    assertPathInTenantRoot(relocatedPath, tenantRoot);
    if (expectedFileName.equals(String.valueOf(rawPath.getFileName()))
        && Files.exists(relocatedPath)
        && Files.isRegularFile(relocatedPath)) {
      return relocatedPath;
    }

    throw new BizException("文件路径不合法");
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
