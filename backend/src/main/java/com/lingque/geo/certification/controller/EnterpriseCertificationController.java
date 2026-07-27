package com.lingque.geo.certification.controller;

import com.lingque.geo.certification.dto.EnterpriseCertificationResponse;
import com.lingque.geo.certification.dto.EnterpriseCertificationReviewRequest;
import com.lingque.geo.certification.dto.EnterpriseCertificationSubmitRequest;
import com.lingque.geo.certification.service.EnterpriseCertificationService;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.file.service.FileService;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/enterprise-certifications")
public class EnterpriseCertificationController {

  private final EnterpriseCertificationService certificationService;

  public EnterpriseCertificationController(EnterpriseCertificationService certificationService) {
    this.certificationService = certificationService;
  }

  @GetMapping("/current")
  public ApiResponse<EnterpriseCertificationResponse> current() {
    return ApiResponse.ok(certificationService.getCurrent());
  }

  @PostMapping("/submit")
  public ApiResponse<EnterpriseCertificationResponse> submit(
      @Valid @RequestBody EnterpriseCertificationSubmitRequest request
  ) {
    return ApiResponse.ok(certificationService.submit(request));
  }

  @GetMapping("/admin")
  public ApiResponse<PageResponse<EnterpriseCertificationResponse>> pageForReview(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "20") long pageSize,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(certificationService.pageForReview(pageNo, pageSize, status, keyword));
  }

  @PutMapping("/{id}/review")
  public ApiResponse<EnterpriseCertificationResponse> review(
      @PathVariable String id,
      @Valid @RequestBody EnterpriseCertificationReviewRequest request
  ) {
    return ApiResponse.ok(certificationService.review(id, request));
  }

  @GetMapping("/{id}/license")
  public ResponseEntity<Resource> licenseForReview(@PathVariable String id) {
    FileService.DownloadFile file = certificationService.getLicenseForReview(id);
    MediaType mediaType = file.mimeType() != null && !file.mimeType().isBlank()
        ? MediaType.parseMediaType(file.mimeType())
        : MediaType.APPLICATION_OCTET_STREAM;
    ContentDisposition disposition = ContentDisposition.inline()
        .filename(file.originalName(), StandardCharsets.UTF_8)
        .build();

    return ResponseEntity.ok()
        .contentType(mediaType)
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
        .body(new FileSystemResource(file.path()));
  }
}
