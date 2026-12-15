package com.lsxuan.sms.domain.verification;

import java.util.Optional;
import java.util.UUID;

public interface VerificationCodeRepository {

    void save(VerificationCode verificationCode);

    void update(VerificationCode verificationCode);

    Optional<VerificationCode> findLatestUsable(String phone, VerificationPurpose purpose);

    Optional<VerificationCode> findById(UUID id);
}