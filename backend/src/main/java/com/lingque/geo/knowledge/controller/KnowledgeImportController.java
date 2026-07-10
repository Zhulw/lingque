package com.lingque.geo.knowledge.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.knowledge.dto.KnowledgeImportRequest;
import com.lingque.geo.knowledge.dto.KnowledgeImportResponse;
import com.lingque.geo.knowledge.service.KnowledgeImportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/knowledge")
public class KnowledgeImportController {

    private final KnowledgeImportService knowledgeImportService;

    public KnowledgeImportController(KnowledgeImportService knowledgeImportService) {
        this.knowledgeImportService = knowledgeImportService;
    }

    @PostMapping("/import/file")
    public ApiResponse<KnowledgeImportResponse> importFromFile(
            @RequestParam("file") MultipartFile file,
            @Valid @ModelAttribute KnowledgeImportRequest request
    ) {
        return new ApiResponse<>(0, "success", knowledgeImportService.importFromFile(file, request));
    }
}
