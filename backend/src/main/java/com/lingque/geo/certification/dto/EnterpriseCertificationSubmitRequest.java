package com.lingque.geo.certification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record EnterpriseCertificationSubmitRequest(
    @NotBlank(message = "企业名称不能为空")
    @Size(max = 128, message = "企业名称不能超过128个字符")
    String companyName,

    @NotBlank(message = "统一社会信用代码不能为空")
    @Pattern(
        regexp = "^[0-9A-HJ-NPQRTUWXY]{18}$",
        message = "统一社会信用代码格式不正确"
    )
    String unifiedSocialCreditCode,

    @NotBlank(message = "法定代表人不能为空")
    @Size(max = 64, message = "法定代表人不能超过64个字符")
    String legalRepresentative,

    @NotBlank(message = "企业类型不能为空")
    @Size(max = 64, message = "企业类型不能超过64个字符")
    String enterpriseType,

    @Size(max = 64, message = "注册资本不能超过64个字符")
    String registeredCapital,

    @NotNull(message = "成立日期不能为空")
    LocalDate establishedDate,

    @NotBlank(message = "注册地址不能为空")
    @Size(max = 255, message = "注册地址不能超过255个字符")
    String registeredAddress,

    @NotBlank(message = "经营范围不能为空")
    @Size(max = 4000, message = "经营范围不能超过4000个字符")
    String businessScope,

    @NotBlank(message = "登记机关不能为空")
    @Size(max = 128, message = "登记机关不能超过128个字符")
    String registrationAuthority,

    @NotNull(message = "请上传营业执照")
    Long licenseFileId
) {
}
