package com.lsxuan.sms.application.verification;

import com.lsxuan.sms.domain.verification.VerificationCode;
import com.lsxuan.sms.domain.verification.VerificationCodeRepository;
import com.lsxuan.sms.domain.verification.VerificationPurpose;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationCodeApplicationServiceTest {

    private static final String PHONE = "13800138000";
    private static final VerificationPurpose PURPOSE = VerificationPurpose.LOGIN;
    private static final String RAW_CODE = "000042";
    private static final String HASH = "stored-code-hash";

    @Mock
    private VerificationCodeHasher hasher;

    @Mock
    private VerificationCodeRepository repository;

    @Mock
    private VerificationCodeSender sender;

    private VerificationCodeApplicationService service;

    @BeforeEach
    void setUp() {

        service = new VerificationCodeApplicationService(new VerificationCodeGenerator(), hasher, repository, sender);
    }

    @Test
    void saveOnlyHashBeforeSendingRawCode() {

        when(hasher.hash(anyString())).thenReturn(HASH);

        service.requestVerificationCode(PHONE, PURPOSE);

        ArgumentCaptor<String> rawCode = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<VerificationCode> saved = ArgumentCaptor.forClass(VerificationCode.class);
        InOrder calls = inOrder(hasher, repository, sender);
        calls.verify(hasher).hash(rawCode.capture());
        calls.verify(repository).save(saved.capture());
        calls.verify(sender).send(PHONE, rawCode.getValue(), PURPOSE);

        assertThat(rawCode.getValue()).matches("[0-9]{6}");
        assertThat(saved.getValue().getPhone()).isEqualTo(PHONE);
        assertThat(saved.getValue().getPurpose()).isEqualTo(PURPOSE);
        assertThat(saved.getValue().getCodeHash()).isEqualTo(HASH);
    }

    @Test
    void doNotSendWhenSavingFails() {

        when(hasher.hash(anyString())).thenReturn(HASH);
        doThrow(new IllegalStateException("Save failed.")).when(repository).save(any(VerificationCode.class));

        assertThatThrownBy(() -> service.requestVerificationCode(PHONE, PURPOSE))
            .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(sender);
    }

    @Test
    void rejectInvalidPhoneOrPurposeBeforePersistence() {

        when(hasher.hash(anyString())).thenReturn(HASH);

        assertThatThrownBy(() -> service.requestVerificationCode("123", PURPOSE))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Phone must be a valid Chinese mobile number.");
        assertThatThrownBy(() -> service.requestVerificationCode(PHONE, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Purpose cannot be empty.");

        verifyNoInteractions(repository, sender);
    }

    @Test
    void persistSuccessfulVerification() {

        VerificationCode code = VerificationCode.create(PHONE, HASH, PURPOSE);
        when(repository.findLatestUsable(PHONE, PURPOSE)).thenReturn(Optional.of(code));
        when(hasher.matches(RAW_CODE, HASH)).thenReturn(true);
        doAnswer(invocation -> {
            assertThat(code.isVerified()).isTrue();
            assertThat(code.getVerifiedAt()).isNotNull();
            assertThat(code.getFailedAttempts()).isZero();
            return null;
        }).when(repository).update(code);

        assertThat(service.verifyCode(PHONE, PURPOSE, RAW_CODE)).isTrue();

        verify(repository).update(code);
        verifyNoInteractions(sender);
    }

    @Test
    void persistFailedAttemptForIncorrectCode() {

        VerificationCode code = VerificationCode.create(PHONE, HASH, PURPOSE);
        when(repository.findLatestUsable(PHONE, PURPOSE)).thenReturn(Optional.of(code));
        when(hasher.matches("000043", HASH)).thenReturn(false);
        doAnswer(invocation -> {
            assertThat(code.isVerified()).isFalse();
            assertThat(code.getFailedAttempts()).isEqualTo(1);
            return null;
        }).when(repository).update(code);

        assertThat(service.verifyCode(PHONE, PURPOSE, "000043")).isFalse();

        verify(repository).update(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"42", "000042 ", "abcdef"})
    void countMalformedSubmissionAsFailedAttempt(String submittedCode) {

        VerificationCode code = VerificationCode.create(PHONE, HASH, PURPOSE);
        when(repository.findLatestUsable(PHONE, PURPOSE)).thenReturn(Optional.of(code));
        when(hasher.matches(submittedCode, HASH)).thenReturn(false);

        assertThat(service.verifyCode(PHONE, PURPOSE, submittedCode)).isFalse();

        verify(hasher).matches(submittedCode, HASH);
        verify(repository).update(code);
        assertThat(code.getFailedAttempts()).isEqualTo(1);
    }

    @Test
    void returnFailureWhenNoUsableCodeExists() {

        when(repository.findLatestUsable(PHONE, PURPOSE)).thenReturn(Optional.empty());

        assertThat(service.verifyCode(PHONE, PURPOSE, RAW_CODE)).isFalse();

        verify(repository, never()).update(any(VerificationCode.class));
        verifyNoInteractions(hasher, sender);
    }

    @Test
    void returnFailureWithoutUpdatingExpiredCode() {

        LocalDateTime expiresAt = LocalDateTime.now().minusMinutes(1);
        VerificationCode code = VerificationCode.reconstitute(UUID.randomUUID(), PHONE, HASH, PURPOSE,
            expiresAt, expiresAt.minusMinutes(5), null, 0);
        when(repository.findLatestUsable(PHONE, PURPOSE)).thenReturn(Optional.of(code));

        assertThat(service.verifyCode(PHONE, PURPOSE, RAW_CODE)).isFalse();

        verify(repository, never()).update(any(VerificationCode.class));
        verifyNoInteractions(hasher, sender);
    }
}
