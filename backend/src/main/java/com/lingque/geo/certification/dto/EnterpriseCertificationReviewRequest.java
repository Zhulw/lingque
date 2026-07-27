package com.lingque.geo.certification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EnterpriseCertificationReviewRequest(
    @NotBlank(message = "审核结果不能为空")
    String status,

    @Size(max = 500, message = "驳回原因不能超过500个字符")
    String rejectReason
) {
}
