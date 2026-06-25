package com.lingque.geo.monitoring;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MonitoringController {
  @GetMapping("/monitoring/summary")
  public Map<String, Object> summary() {
    return Map.of(
        "sampledAt", Instant.now().toString(),
        "mentionRate", 72.8,
        "recommendRate", 41.6,
        "platforms", List.of("豆包", "DeepSeek", "Kimi", "通义千问", "腾讯混元", "文心一言")
    );
  }
}
