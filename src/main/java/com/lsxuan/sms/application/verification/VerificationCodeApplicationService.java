package com.lsxuan.sms.application.verification;

import com.lsxuan.sms.domain.verification.VerificationCode;
import com.lsxuan.sms.domain.verification.VerificationCodeRepository;
import com.lsxuan.sms.domain.verification.VerificationPurpose;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class VerificationCodeApplicationService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("1[3-9][0-9]{9}");
    private static final Pattern CODE_PATTERN = Pattern.compile("[0-9]{6}");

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

        validateTarget(phone, purpose);

        String rawCode = verificationCodeGenerator.generate();
        String codeHash = verificationCodeHasher.hash(rawCode);
        VerificationCode verificationCode = VerificationCode.create(phone, codeHash, purpose);

        verificationCodeRepository.save(verificationCode);
        verificationCodeSender.send(phone, rawCode, purpose);
    }

    @Transactional
    public boolean verifyCode(String phone, VerificationPurpose purpose, String submittedCode) {

        validateTarget(phone, purpose);

        VerificationCode verificationCode = verificationCodeRepository.findLatestUsable(phone, purpose).orElse(null);
        if (verificationCode == null || !verificationCode.isUsable()) {
            return false;
        }

        boolean matches = submittedCode != null && CODE_PATTERN.matcher(submittedCode).matches()
            && verificationCodeHasher.matches(submittedCode, verificationCode.getCodeHash());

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

    private void validateTarget(String phone, VerificationPurpose purpose) {

        if (phone == null || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException("Phone must be a valid Chinese mobile number.");
        }
        if (purpose == null) {
            throw new IllegalArgumentException("Purpose cannot be empty.");
        }
    }
}
