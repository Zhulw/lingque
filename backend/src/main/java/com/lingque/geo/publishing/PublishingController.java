package com.lingque.geo.publishing;

import java.time.Instant;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublishingController {
  @PostMapping("/publishing/tasks")
  public Map<String, Object> createTask(@RequestBody Map<String, Object> request) {
    return Map.of(
        "id", "task-" + Instant.now().toEpochMilli(),
        "status", "READY",
        "source", "JAVA_BACKEND",
        "request", request
    );
  }
}
