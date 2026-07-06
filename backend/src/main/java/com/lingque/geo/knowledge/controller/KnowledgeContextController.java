package com.lingque.geo.knowledge.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.knowledge.dto.KnowledgeContextDtos.KnowledgeContextResponse;
import com.lingque.geo.knowledge.service.KnowledgeContextService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/knowledge")
public class KnowledgeContextController {

    private final KnowledgeContextService knowledgeContextService;

    public KnowledgeContextController(KnowledgeContextService knowledgeContextService) {
        this.knowledgeContextService = knowledgeContextService;
    }

    @GetMapping("/context")
    public ApiResponse<KnowledgeContextResponse> context(
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(knowledgeContextService.buildContext(scene, keyword, limit));
    }
}
