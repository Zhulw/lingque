package com.lingque.geo.file.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.file.dto.FileResponse;
import com.lingque.geo.file.service.FileService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/files")
public class FileController {

  private final FileService fileService;

  public FileController(FileService fileService) {
    this.fileService = fileService;
  }

  @PostMapping("/upload")
  public ApiResponse<FileResponse> upload(@RequestParam("file") MultipartFile file) {
    return ApiResponse.ok(fileService.upload(file));
  }

  @GetMapping("/{id}")
  public ApiResponse<FileResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(fileService.getById(id));
  }

  @GetMapping("/download/{fileName}")
  public ResponseEntity<Resource> download(@PathVariable String fileName) {
    Path filePath = fileService.getFilePath(fileName);
    try {
      byte[] data = Files.readAllBytes(filePath);
      ByteArrayResource resource = new ByteArrayResource(data);

      return ResponseEntity.ok()
          .contentType(MediaType.APPLICATION_OCTET_STREAM)
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
          .body(resource);
    } catch (IOException e) {
      return ResponseEntity.notFound().build();
    }
  }

  @GetMapping
  public ApiResponse<PageResponse<FileResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String fileType
  ) {
    return ApiResponse.ok(fileService.page(pageNo, pageSize, fileType));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    fileService.delete(id);
    return ApiResponse.ok();
  }
}
