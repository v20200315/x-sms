package com.lsxuan.sms.domain.verification;

import com.github.f4b6a3.uuid.UuidCreator;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
public class VerificationCode {

    private static final int VALIDITY_MINUTES = 5;
    private static final int MAX_FAILED_ATTEMPTS = 5;

    private UUID id;
    private String phone;
    private String codeHash;
    private VerificationPurpose purpose;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime verifiedAt;
    private int failedAttempts;

    protected VerificationCode() {
    }

    /**
     * Create a new verification code.
     */
    public static VerificationCode create(String phone, String codeHash, VerificationPurpose purpose) {

        validatePhone(phone);
        validateCodeHash(codeHash);
        validatePurpose(purpose);

        VerificationCode verificationCode = new VerificationCode();

        LocalDateTime now = LocalDateTime.now();

        verificationCode.id = UuidCreator.getTimeOrderedEpoch();
        verificationCode.phone = phone;
        verificationCode.codeHash = codeHash;
        verificationCode.purpose = purpose;
        verificationCode.expiresAt = now.plusMinutes(VALIDITY_MINUTES);
        verificationCode.createdAt = now;
        verificationCode.verifiedAt = null;
        verificationCode.failedAttempts = 0;

        return verificationCode;
    }

    /**
     * Reconstitute an existing verification code from persistence.
     */
    public static VerificationCode reconstitute(UUID id, String phone, String codeHash, VerificationPurpose purpose,
        LocalDateTime expiresAt, LocalDateTime createdAt, LocalDateTime verifiedAt, int failedAttempts) {

        validateId(id);
        validatePhone(phone);
        validateCodeHash(codeHash);
        validatePurpose(purpose);
        validateExpiresAt(expiresAt);
        validateCreatedAt(createdAt);
        validateFailedAttempts(failedAttempts);

        if (expiresAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("Expiration time cannot be before creation time.");
        }

        VerificationCode verificationCode = new VerificationCode();

        verificationCode.id = id;
        verificationCode.phone = phone;
        verificationCode.codeHash = codeHash;
        verificationCode.purpose = purpose;
        verificationCode.expiresAt = expiresAt;
        verificationCode.createdAt = createdAt;
        verificationCode.verifiedAt = verifiedAt;
        verificationCode.failedAttempts = failedAttempts;

        return verificationCode;
    }

    /**
     * Check whether the verification code has expired.
     */
    public boolean isExpired() {

        return !LocalDateTime.now().isBefore(this.expiresAt);
    }

    /**
     * Check whether the verification code has been verified.
     */
    public boolean isVerified() {

        return this.verifiedAt != null;
    }

    /**
     * Check whether the maximum number of failed attempts has been reached.
     */
    public boolean isLocked() {

        return this.failedAttempts >= MAX_FAILED_ATTEMPTS;
    }

    /**
     * Check whether the verification code can still be used.
     */
    public boolean isUsable() {

        return !isExpired() && !isVerified() && !isLocked();
    }

    /**
     * Record a failed verification attempt.
     */
    public void recordFailedAttempt() {

        if (!isUsable()) {
            throw new IllegalStateException("Verification code is no longer usable.");
        }

        this.failedAttempts++;
    }

    /**
     * Mark the verification code as successfully verified.
     */
    public void verify() {

        if (!isUsable()) {
            throw new IllegalStateException("Verification code is no longer usable.");
        }

        this.verifiedAt = LocalDateTime.now();
    }

    private static void validateId(UUID id) {

        if (id == null) {
            throw new IllegalArgumentException("Id cannot be empty.");
        }
    }

    private static void validatePhone(String phone) {

        if (phone == null || !phone.matches("1[3-9]\\d{9}")) {
            throw new IllegalArgumentException("Phone must be a valid Chinese mobile number.");
        }
    }

    private static void validateCodeHash(String codeHash) {

        if (codeHash == null || codeHash.isBlank()) {
            throw new IllegalArgumentException("CodeHash cannot be empty.");
        }
    }

    private static void validatePurpose(VerificationPurpose purpose) {

        if (purpose == null) {
            throw new IllegalArgumentException("Purpose cannot be empty.");
        }
    }

    private static void validateExpiresAt(LocalDateTime expiresAt) {

        if (expiresAt == null) {
            throw new IllegalArgumentException("ExpiresAt cannot be empty.");
        }
    }

    private static void validateCreatedAt(LocalDateTime createdAt) {

        if (createdAt == null) {
            throw new IllegalArgumentException("CreatedAt cannot be empty.");
        }
    }

    private static void validateFailedAttempts(int failedAttempts) {

        if (failedAttempts < 0 || failedAttempts > MAX_FAILED_ATTEMPTS) {
            throw new IllegalArgumentException("FailedAttempts must be between 0 and 5.");
        }
    }
}