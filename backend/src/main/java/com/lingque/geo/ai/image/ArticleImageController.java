package com.lingque.geo.ai.image;

import com.lingque.geo.ai.image.ArticleImageDtos.BrandTemplate;
import com.lingque.geo.ai.image.ArticleImageDtos.GenerateRequest;
import com.lingque.geo.ai.image.ArticleImageDtos.ImagePlan;
import com.lingque.geo.ai.image.ArticleImageDtos.ImageStats;
import com.lingque.geo.ai.image.ArticleImageDtos.ImageTask;
import com.lingque.geo.ai.image.ArticleImageDtos.PlanRequest;
import com.lingque.geo.ai.image.ArticleImageDtos.TemplateRequest;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/content")
public class ArticleImageController {
    private final ArticleImageService service;

    public ArticleImageController(ArticleImageService service) {
        this.service = service;
    }

    @PostMapping("/articles/{articleId}/image-plan")
    public ApiResponse<ImagePlan> plan(@PathVariable Long articleId, @Valid @RequestBody PlanRequest request) {
        return new ApiResponse<>(0, "success", service.plan(articleId, request));
    }

    @PostMapping("/articles/{articleId}/images")
    public ApiResponse<ImageTask> generate(@PathVariable Long articleId, @Valid @RequestBody GenerateRequest request) {
        return new ApiResponse<>(0, "success", service.generate(articleId, request));
    }

    @PostMapping("/image-tasks/{taskId}/generate")
    public ApiResponse<ImageTask> generatePlanned(@PathVariable Long taskId) {
        return new ApiResponse<>(0, "success", service.generatePlanned(taskId));
    }

    @PostMapping("/image-tasks/{taskId}/regenerate")
    public ApiResponse<ImageTask> regenerate(@PathVariable Long taskId) {
        return new ApiResponse<>(0, "success", service.regenerate(taskId));
    }

    @GetMapping("/image-tasks/{taskId}")
    public ApiResponse<ImageTask> get(@PathVariable Long taskId) {
        return new ApiResponse<>(0, "success", service.get(taskId));
    }

    @DeleteMapping("/image-tasks/{taskId}")
    public ApiResponse<Void> remove(@PathVariable Long taskId) {
        service.remove(taskId);
        return new ApiResponse<>(0, "success", null);
    }

    @PostMapping("/image-tasks/{taskId}/use")
    public ApiResponse<ImageTask> markUsed(@PathVariable Long taskId) {
        return new ApiResponse<>(0, "success", service.markUsed(taskId));
    }

    @GetMapping("/articles/{articleId}/images")
    public ApiResponse<List<ImageTask>> list(@PathVariable Long articleId) {
        return new ApiResponse<>(0, "success", service.list(articleId));
    }

    @GetMapping("/articles/{articleId}/image-stats")
    public ApiResponse<ImageStats> stats(@PathVariable Long articleId) {
        return new ApiResponse<>(0, "success", service.stats(articleId));
    }

    @PostMapping("/image-templates")
    public ApiResponse<BrandTemplate> createTemplate(@Valid @RequestBody TemplateRequest request) {
        return new ApiResponse<>(0, "success", service.createTemplate(request));
    }

    @GetMapping("/image-templates")
    public ApiResponse<List<BrandTemplate>> listTemplates() {
        return new ApiResponse<>(0, "success", service.listTemplates());
    }

    @DeleteMapping("/image-templates/{id}")
    public ApiResponse<Void> removeTemplate(@PathVariable Long id) {
        service.removeTemplate(id);
        return new ApiResponse<>(0, "success", null);
    }
}
