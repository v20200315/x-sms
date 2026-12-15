package com.lsxuan.sms.interfaces.api.v1.verification.dto;

import com.lsxuan.sms.domain.verification.VerificationPurpose;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VerifyCodeRequest(
    @NotNull @Pattern(regexp = "1[3-9][0-9]{9}") String phone,
    @NotNull VerificationPurpose purpose,
    @NotNull @Pattern(regexp = "[0-9]{6}") String code
) {
}
