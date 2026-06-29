package com.lingque.geo.file.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.file.dto.FileResponse;
import com.lingque.geo.file.entity.FileRecordEntity;
import com.lingque.geo.file.mapper.FileRecordMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileService extends ServiceImpl<FileRecordMapper, FileRecordEntity> {

  @Value("${lingque.storage.local-root}")
  private String localRoot;

  public FileResponse upload(MultipartFile file) {
    Long tenantId = UserContext.getTenantId();
    Long userId = UserContext.getUserId();

    String originalFilename = file.getOriginalFilename();
    String extension = "";
    if (originalFilename != null && originalFilename.contains(".")) {
      extension = originalFilename.substring(originalFilename.lastIndexOf("."));
    }
    String fileName = UUID.randomUUID().toString() + extension;

    String fileType = getFileExtension(originalFilename);

    Path storagePath = Paths.get(localRoot, String.valueOf(tenantId));
    try {
      Files.createDirectories(storagePath);
      Path filePath = storagePath.resolve(fileName);
      Files.write(filePath, file.getBytes());

      FileRecordEntity entity = new FileRecordEntity();
      entity.tenantId = tenantId;
      entity.fileName = fileName;
      entity.originalName = originalFilename;
      entity.filePath = filePath.toString();
      entity.fileUrl = "/api/v1/files/download/" + fileName;
      entity.fileSize = file.getSize();
      entity.fileType = fileType;
      entity.mimeType = file.getContentType();
      entity.storageType = "local";
      entity.createdBy = userId;
      entity.deleted = 0;

      save(entity);
      return FileResponse.from(entity);
    } catch (IOException e) {
      throw new BizException("文件上传失败: " + e.getMessage());
    }
  }

  public FileResponse getById(String id) {
    Long fileId;
    try {
      fileId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("文件ID格式不正确");
    }

    FileRecordEntity entity = getById(fileId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("文件不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权访问该文件");
    }

    return FileResponse.from(entity);
  }

  public Path getFilePath(String fileName) {
    Long tenantId = UserContext.getTenantId();
    LambdaQueryWrapper<FileRecordEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(FileRecordEntity::getFileName, fileName);
    wrapper.eq(FileRecordEntity::getTenantId, tenantId);
    wrapper.eq(FileRecordEntity::getDeleted, 0);

    FileRecordEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("文件不存在");
    }

    return Paths.get(entity.filePath);
  }

  public PageResponse<FileResponse> page(long pageNo, long pageSize, String fileType) {
    LambdaQueryWrapper<FileRecordEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(FileRecordEntity::getDeleted, 0);

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null) {
      wrapper.eq(FileRecordEntity::getTenantId, currentTenantId);
    }

    if (StringUtils.hasText(fileType)) {
      wrapper.eq(FileRecordEntity::getFileType, fileType);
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
    Long fileId;
    try {
      fileId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("文件ID格式不正确");
    }

    FileRecordEntity entity = getById(fileId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("文件不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权删除该文件");
    }

    try {
      Files.deleteIfExists(Paths.get(entity.filePath));
    } catch (IOException e) {
      // 忽略删除文件的错误
    }

    entity.deleted = 1;
    updateById(entity);
  }

  private String getFileExtension(String filename) {
    if (filename == null || !filename.contains(".")) {
      return "";
    }
    return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
  }
}
