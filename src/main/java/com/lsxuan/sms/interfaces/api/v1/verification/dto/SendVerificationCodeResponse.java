package com.lsxuan.sms.interfaces.api.v1.verification.dto;

public record SendVerificationCodeResponse(boolean success, String message, int expiresIn, int retryAfter) {
}
