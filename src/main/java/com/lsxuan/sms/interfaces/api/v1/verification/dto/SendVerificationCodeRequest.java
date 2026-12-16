package com.lsxuan.sms.interfaces.api.v1.verification.dto;

import com.lsxuan.sms.domain.verification.VerificationPurpose;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SendVerificationCodeRequest(
    @NotNull(message = "Phone must be a valid Chinese mobile number.")
    @Pattern(regexp = "1[3-9][0-9]{9}", message = "Phone must be a valid Chinese mobile number.")
    String phone,
    @NotNull(message = "Purpose cannot be empty.")
    VerificationPurpose purpose) {
}
