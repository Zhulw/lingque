package com.lingque.geo.media;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.media.dto.MediaOutletCreateRequest;
import com.lingque.geo.media.dto.MediaOutletResponse;
import com.lingque.geo.media.dto.MediaOutletUpdateRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/media")
public class MediaController {
  private final MediaService mediaService;

  public MediaController(MediaService mediaService) {
    this.mediaService = mediaService;
  }

  @GetMapping
  public ApiResponse<List<MediaOutlet>> list(
      @RequestHeader(value = "x-tenant-id", required = false) String tenantId,
      @RequestParam(value = "category", required = false) MediaCategory category,
      @RequestParam(value = "q", required = false) String q
  ) {
    return ApiResponse.ok(mediaService.list(category, q));
  }

  @PostMapping
  public ApiResponse<MediaOutletResponse> create(@Valid @RequestBody MediaOutletCreateRequest request) {
    return ApiResponse.ok(mediaService.create(request));
  }

  @GetMapping("/{id}")
  public ApiResponse<MediaOutletResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(mediaService.getById(id));
  }

  @GetMapping("/page")
  public ApiResponse<PageResponse<MediaOutletResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(value = "category", required = false) MediaCategory category,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(mediaService.page(pageNo, pageSize, category, keyword));
  }

  @PutMapping("/{id}")
  public ApiResponse<MediaOutletResponse> update(
      @PathVariable String id,
      @Valid @RequestBody MediaOutletUpdateRequest request
  ) {
    return ApiResponse.ok(mediaService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    mediaService.delete(id);
    return ApiResponse.ok();
  }
}
