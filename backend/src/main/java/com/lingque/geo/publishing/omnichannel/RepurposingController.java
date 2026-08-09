package com.lingque.geo.publishing.omnichannel;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/publishing/repurpose")
public class RepurposingController {

    @PostMapping("/format")
    public Map<String, Object> formatContent(@RequestBody Map<String, String> request) {
        String content = request.getOrDefault("content", "");
        String platform = request.getOrDefault("platform", "twitter");
        
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        
        if ("twitter".equalsIgnoreCase(platform)) {
            response.put("formatted", "🧵 1/5 " + content.substring(0, Math.min(content.length(), 100)) + "... #GEO");
        } else if ("xiaohongshu".equalsIgnoreCase(platform)) {
            response.put("formatted", "🌟【干货分享】 " + content + " 💡点赞收藏不迷路~");
        } else {
            response.put("formatted", content);
        }
        
        return response;
    }
}
