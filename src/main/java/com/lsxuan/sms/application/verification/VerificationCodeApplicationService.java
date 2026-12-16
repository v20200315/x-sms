package com.lsxuan.sms.application.verification;

import com.lsxuan.sms.domain.verification.VerificationCode;
import com.lsxuan.sms.domain.verification.VerificationCodeRepository;
import com.lsxuan.sms.domain.verification.VerificationPurpose;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationCodeApplicationService {

    private final VerificationCodeGenerator verificationCodeGenerator;
    private final VerificationCodeHasher verificationCodeHasher;
    private final VerificationCodeRepository verificationCodeRepository;
    private final VerificationCodeSender verificationCodeSender;

    public VerificationCodeApplicationService(VerificationCodeGenerator verificationCodeGenerator,
        VerificationCodeHasher verificationCodeHasher, VerificationCodeRepository verificationCodeRepository,
        VerificationCodeSender verificationCodeSender) {

        this.verificationCodeGenerator = verificationCodeGenerator;
        this.verificationCodeHasher = verificationCodeHasher;
        this.verificationCodeRepository = verificationCodeRepository;
        this.verificationCodeSender = verificationCodeSender;
    }

    @Transactional
    public void requestVerificationCode(String phone, VerificationPurpose purpose) {

        String rawCode = verificationCodeGenerator.generate();
        String codeHash = verificationCodeHasher.hash(rawCode);
        VerificationCode verificationCode = VerificationCode.create(phone, codeHash, purpose);

        verificationCodeRepository.save(verificationCode);
        verificationCodeSender.send(phone, rawCode, purpose);
    }

    @Transactional
    public boolean verifyCode(String phone, VerificationPurpose purpose, String submittedCode) {

        VerificationCode verificationCode = verificationCodeRepository.findLatestUsable(phone, purpose).orElse(null);
        if (verificationCode == null || !verificationCode.isUsable()) {
            return false;
        }

        boolean matches = verificationCodeHasher.matches(submittedCode, verificationCode.getCodeHash());

        try {
            if (matches) {
                verificationCode.verify();
            } else {
                verificationCode.recordFailedAttempt();
            }
        } catch (IllegalStateException ex) {
            // The domain rechecks usability; a code can expire after lookup.
            return false;
        }

        verificationCodeRepository.update(verificationCode);
        return matches;
    }
}
