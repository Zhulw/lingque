package com.lingque.geo.file.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.file.dto.FileResponse;
import com.lingque.geo.file.service.FileService;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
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

  @GetMapping("/{id}/download")
  public ResponseEntity<Resource> downloadById(@PathVariable String id) {
    FileService.DownloadFile file = fileService.getDownloadFileById(id);
    return buildDownloadResponse(file);
  }

  @GetMapping("/{id}/thumbnail")
  public ResponseEntity<Resource> thumbnailById(@PathVariable String id) {
    FileService.DownloadFile file = fileService.getThumbnailFileById(id);
    return buildInlineResponse(file);
  }

  @GetMapping("/download/{fileName}")
  public ResponseEntity<Resource> downloadByFileName(@PathVariable String fileName) {
    FileService.DownloadFile file = fileService.getDownloadFileByFileName(fileName);
    return buildDownloadResponse(file);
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

  private ResponseEntity<Resource> buildInlineResponse(FileService.DownloadFile file) {
    Resource resource = new FileSystemResource(file.path());

    MediaType mediaType = file.mimeType() != null && !file.mimeType().isBlank()
        ? MediaType.parseMediaType(file.mimeType())
        : MediaType.APPLICATION_OCTET_STREAM;

    ContentDisposition disposition = ContentDisposition.inline()
        .filename(file.fileName(), StandardCharsets.UTF_8)
        .build();

    return ResponseEntity.ok()
        .contentType(mediaType)
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
        .body(resource);
  }

  private ResponseEntity<Resource> buildDownloadResponse(FileService.DownloadFile file) {
    Resource resource = new FileSystemResource(file.path());

    String downloadName = file.originalName() != null && !file.originalName().isBlank()
        ? file.originalName()
        : file.fileName();

    MediaType mediaType = file.mimeType() != null && !file.mimeType().isBlank()
        ? MediaType.parseMediaType(file.mimeType())
        : MediaType.APPLICATION_OCTET_STREAM;

    ContentDisposition disposition = ContentDisposition.attachment()
        .filename(downloadName, StandardCharsets.UTF_8)
        .build();

    return ResponseEntity.ok()
        .contentType(mediaType)
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
        .body(resource);
  }
}
