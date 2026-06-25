package com.lingque.geo.media;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MediaController {
  private final MediaService mediaService;

  public MediaController(MediaService mediaService) {
    this.mediaService = mediaService;
  }

  @GetMapping("/media")
  public List<MediaOutlet> list(
      @RequestHeader(value = "x-tenant-id", required = false) String tenantId,
      @RequestParam(value = "category", required = false) MediaCategory category,
      @RequestParam(value = "q", required = false) String q
  ) {
    return mediaService.list(category, q);
  }
}
