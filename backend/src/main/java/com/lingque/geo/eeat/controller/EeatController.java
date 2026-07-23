package com.lingque.geo.eeat.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.eeat.dto.EeatAssessmentCreateRequest;
import com.lingque.geo.eeat.dto.EeatAssessmentResponse;
import com.lingque.geo.eeat.dto.EeatSuggestionResponse;
import com.lingque.geo.eeat.service.EeatService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/eeat")
public class EeatController {

  private final EeatService eeatService;

  public EeatController(EeatService eeatService) {
    this.eeatService = eeatService;
  }

  @PostMapping("/assessments")
  public ApiResponse<EeatAssessmentResponse> createAndRun(
      @Valid @RequestBody EeatAssessmentCreateRequest request) {
    return ApiResponse.ok(eeatService.createAndRun(request));
  }

  @GetMapping("/assessments")
  public ApiResponse<PageResponse<EeatAssessmentResponse>> pageAssessments(
      @RequestParam(defaultValue = "1") int pageNo,
      @RequestParam(defaultValue = "10") int pageSize) {
    return ApiResponse.ok(eeatService.pageAssessments(pageNo, pageSize));
  }

  @GetMapping("/assessments/{id}")
  public ApiResponse<EeatAssessmentResponse> getAssessment(@PathVariable Long id) {
    return ApiResponse.ok(eeatService.getAssessment(id));
  }

  @GetMapping("/assessments/{assessmentId}/suggestions")
  public ApiResponse<List<EeatSuggestionResponse>> getSuggestions(
      @PathVariable Long assessmentId) {
    return ApiResponse.ok(eeatService.getSuggestions(assessmentId));
  }

  @PutMapping("/suggestions/{id}/status")
  public ApiResponse<Void> updateSuggestionStatus(
      @PathVariable Long id,
      @RequestBody Map<String, String> body) {
    eeatService.updateSuggestionStatus(id, body.get("status"));
    return ApiResponse.ok();
  }

  @DeleteMapping("/assessments/{id}")
  public ApiResponse<Void> deleteAssessment(@PathVariable Long id) {
    eeatService.deleteAssessment(id);
    return ApiResponse.ok();
  }

  @PostMapping("/assessments/{id}/auto-enhance")
  public ApiResponse<EeatAssessmentResponse> autoEnhance(@PathVariable Long id) {
    return ApiResponse.ok(eeatService.autoEnhance(id));
  }
}
