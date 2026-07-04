package com.lingque.geo.crawler.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CrawlerTaskCreateRequest(
    @NotBlank(message = "任务名称不能为空")
    String name,

    @NotBlank(message = "品牌名称不能为空")
    String brandName,

    String brandDomain,

    @NotEmpty(message = "检测问题不能为空")
    List<String> questions,

    List<String> providers
) {
}
