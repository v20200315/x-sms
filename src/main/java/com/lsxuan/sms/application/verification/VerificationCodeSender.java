package com.lsxuan.sms.application.verification;

import com.lsxuan.sms.domain.verification.VerificationPurpose;

public interface VerificationCodeSender {

    void send(String phone, String rawCode, VerificationPurpose purpose);
}
