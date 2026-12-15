package com.lsxuan.sms.domain.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificationCodeTest {

    private static final String PHONE = "13800138000";
    private static final String CODE_HASH = "hashed-code";
    private static final UUID ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 15, 12, 0);
    private static final LocalDateTime EXPIRES_AT = CREATED_AT.plusMinutes(5);

    @Test
    void createVerificationCodeSuccessfully() {
        VerificationCode code = VerificationCode.create(PHONE, CODE_HASH, VerificationPurpose.REGISTRATION);

        assertThat(code.getId()).isNotNull();
        assertThat(code.getPhone()).isEqualTo(PHONE);
        assertThat(code.getCodeHash()).isEqualTo(CODE_HASH);
        assertThat(code.getPurpose()).isEqualTo(VerificationPurpose.REGISTRATION);
        assertThat(code.getCreatedAt()).isNotNull();
        assertThat(code.getExpiresAt()).isEqualTo(code.getCreatedAt().plusMinutes(5));
        assertThat(code.getVerifiedAt()).isNull();
        assertThat(code.getFailedAttempts()).isZero();
        assertThat(code.isVerified()).isFalse();
        assertThat(code.isLocked()).isFalse();
        assertThat(code.isUsable()).isTrue();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "123", "1380013800", "23800138000", "10800138000", "abcdefghijk"})
    void rejectInvalidChineseMobileNumber(String phone) {
        assertThatThrownBy(() -> VerificationCode.create(phone, CODE_HASH, VerificationPurpose.REGISTRATION))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Phone must be a valid Chinese mobile number.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void rejectEmptyCodeHash(String codeHash) {
        assertThatThrownBy(() -> VerificationCode.create(PHONE, codeHash, VerificationPurpose.LOGIN))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("CodeHash cannot be empty.");
    }

    @Test
    void rejectNullVerificationPurpose() {
        assertThatThrownBy(() -> VerificationCode.create(PHONE, CODE_HASH, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Purpose cannot be empty.");
    }

    @Test
    void reconstituteVerificationCodeSuccessfully() {
        LocalDateTime verifiedAt = CREATED_AT.plusMinutes(1);

        VerificationCode code = VerificationCode.reconstitute(
            ID,
            PHONE,
            CODE_HASH,
            VerificationPurpose.PASSWORD_RESET,
            EXPIRES_AT,
            CREATED_AT,
            verifiedAt,
            2
        );

        assertThat(code.getId()).isEqualTo(ID);
        assertThat(code.getPhone()).isEqualTo(PHONE);
        assertThat(code.getCodeHash()).isEqualTo(CODE_HASH);
        assertThat(code.getPurpose()).isEqualTo(VerificationPurpose.PASSWORD_RESET);
        assertThat(code.getExpiresAt()).isEqualTo(EXPIRES_AT);
        assertThat(code.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(code.getVerifiedAt()).isEqualTo(verifiedAt);
        assertThat(code.getFailedAttempts()).isEqualTo(2);
    }

    @Test
    void rejectReconstitutionWhenIdIsNull() {
        assertThatThrownBy(() -> reconstitute(null, PHONE, CODE_HASH, VerificationPurpose.LOGIN, EXPIRES_AT, CREATED_AT, null, 0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Id cannot be empty.");
    }

    @Test
    void rejectReconstitutionWhenPhoneIsInvalid() {
        assertThatThrownBy(() -> reconstitute(ID, "123", CODE_HASH, VerificationPurpose.LOGIN, EXPIRES_AT, CREATED_AT, null, 0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Phone must be a valid Chinese mobile number.");
    }

    @Test
    void rejectReconstitutionWhenCodeHashIsEmpty() {
        assertThatThrownBy(() -> reconstitute(ID, PHONE, " ", VerificationPurpose.LOGIN, EXPIRES_AT, CREATED_AT, null, 0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("CodeHash cannot be empty.");
    }

    @Test
    void rejectReconstitutionWhenPurposeIsNull() {
        assertThatThrownBy(() -> reconstitute(ID, PHONE, CODE_HASH, null, EXPIRES_AT, CREATED_AT, null, 0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Purpose cannot be empty.");
    }

    @Test
    void rejectReconstitutionWhenExpiresAtIsNull() {
        assertThatThrownBy(() -> reconstitute(ID, PHONE, CODE_HASH, VerificationPurpose.LOGIN, null, CREATED_AT, null, 0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("ExpiresAt cannot be empty.");
    }

    @Test
    void rejectReconstitutionWhenCreatedAtIsNull() {
        assertThatThrownBy(() -> reconstitute(ID, PHONE, CODE_HASH, VerificationPurpose.LOGIN, EXPIRES_AT, null, null, 0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("CreatedAt cannot be empty.");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 6})
    void rejectReconstitutionWhenFailedAttemptsAreOutOfRange(int failedAttempts) {
        assertThatThrownBy(() -> reconstitute(ID, PHONE, CODE_HASH, VerificationPurpose.LOGIN, EXPIRES_AT, CREATED_AT, null, failedAttempts))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("FailedAttempts must be between 0 and 5.");
    }

    @Test
    void rejectReconstitutionWhenExpirationIsBeforeCreation() {
        assertThatThrownBy(() -> reconstitute(
            ID,
            PHONE,
            CODE_HASH,
            VerificationPurpose.LOGIN,
            CREATED_AT.minusMinutes(1),
            CREATED_AT,
            null,
            0
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Expiration time cannot be before creation time.");
    }

    @Test
    void newlyCreatedCodeIsNotExpired() {
        VerificationCode code = VerificationCode.create(PHONE, CODE_HASH, VerificationPurpose.LOGIN);

        assertThat(code.isExpired()).isFalse();
        assertThat(code.isUsable()).isTrue();
    }

    @Test
    void verifiedCodeIsMarkedAsVerified() {
        LocalDateTime verifiedAt = CREATED_AT.plusMinutes(1);
        VerificationCode code = reconstitute(
            ID,
            PHONE,
            CODE_HASH,
            VerificationPurpose.REGISTRATION,
            EXPIRES_AT,
            CREATED_AT,
            verifiedAt,
            0
        );

        assertThat(code.isVerified()).isTrue();
        assertThat(code.getVerifiedAt()).isEqualTo(verifiedAt);
    }

    @Test
    void verifyCodeSuccessfully() {
        VerificationCode code = VerificationCode.create(PHONE, CODE_HASH, VerificationPurpose.LOGIN);

        code.verify();

        assertThat(code.isVerified()).isTrue();
        assertThat(code.getVerifiedAt()).isNotNull();
        assertThat(code.isUsable()).isFalse();
    }

    @Test
    void rejectVerificationWhenCodeHasAlreadyBeenVerified() {
        VerificationCode code = VerificationCode.create(PHONE, CODE_HASH, VerificationPurpose.LOGIN);
        code.verify();

        assertThatThrownBy(code::verify)
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Verification code is no longer usable.");
    }

    @Test
    void recordFailedVerificationAttempts() {
        VerificationCode code = VerificationCode.create(PHONE, CODE_HASH, VerificationPurpose.REGISTRATION);

        code.recordFailedAttempt();
        code.recordFailedAttempt();

        assertThat(code.getFailedAttempts()).isEqualTo(2);
        assertThat(code.isLocked()).isFalse();
        assertThat(code.isUsable()).isTrue();
    }

    @Test
    void lockCodeAfterFiveFailedAttempts() {
        VerificationCode code = VerificationCode.create(PHONE, CODE_HASH, VerificationPurpose.LOGIN);

        for (int attempt = 0; attempt < 5; attempt++) {
            code.recordFailedAttempt();
        }

        assertThat(code.getFailedAttempts()).isEqualTo(5);
        assertThat(code.isLocked()).isTrue();
        assertThat(code.isUsable()).isFalse();
    }

    @Test
    void rejectFurtherFailedAttemptsAfterLocking() {
        VerificationCode code = VerificationCode.create(PHONE, CODE_HASH, VerificationPurpose.PASSWORD_RESET);

        for (int attempt = 0; attempt < 5; attempt++) {
            code.recordFailedAttempt();
        }

        assertThatThrownBy(code::recordFailedAttempt)
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Verification code is no longer usable.");
        assertThat(code.getFailedAttempts()).isEqualTo(5);
    }

    @Test
    void rejectVerificationWhenCodeHasExpired() {
        LocalDateTime createdAt = LocalDateTime.now().minusMinutes(10);
        LocalDateTime expiresAt = LocalDateTime.now().minusMinutes(1);
        VerificationCode code = reconstitute(
            ID,
            PHONE,
            CODE_HASH,
            VerificationPurpose.LOGIN,
            expiresAt,
            createdAt,
            null,
            0
        );

        assertThat(code.isExpired()).isTrue();
        assertThat(code.isUsable()).isFalse();
        assertThatThrownBy(code::verify)
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Verification code is no longer usable.");
    }

    private static VerificationCode reconstitute(UUID id, String phone, String codeHash, VerificationPurpose purpose,
        LocalDateTime expiresAt, LocalDateTime createdAt, LocalDateTime verifiedAt, int failedAttempts) {

        return VerificationCode.reconstitute(id, phone, codeHash, purpose, expiresAt, createdAt, verifiedAt, failedAttempts);
    }
}
