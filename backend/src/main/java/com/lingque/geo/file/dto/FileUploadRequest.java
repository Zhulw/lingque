package com.lingque.geo.file.dto;

import jakarta.validation.constraints.NotBlank;

public record FileUploadRequest(
    @NotBlank(message = "文件名不能为空")
    String fileName,
    String originalName,
    String fileType,
    String mimeType
) {}
