package com.lingque.geo.i18n.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CrossBorderGenerateRequest(
        @NotBlank(message = "文章ID不能为空")
        String articleId,

        @NotEmpty(message = "目标市场不能为空")
        List<Long> localeIds,

        String provider
) {
}
