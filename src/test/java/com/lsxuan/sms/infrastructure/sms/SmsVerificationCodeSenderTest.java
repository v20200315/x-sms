package com.lsxuan.sms.infrastructure.sms;

import com.lsxuan.sms.domain.verification.VerificationPurpose;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class SmsVerificationCodeSenderTest {

    private static final String PHONE = "13800138000";
    private static final String CODE = "000042";

    @Mock
    private SmsProvider smsProvider;

    private SmsVerificationCodeSender sender;

    @BeforeEach
    void setUp() {

        sender = new SmsVerificationCodeSender(smsProvider);
    }

    @ParameterizedTest
    @CsvSource({"REGISTRATION, registration", "LOGIN, login", "PASSWORD_RESET, password reset"})
    void sendPurposeSpecificMessageToRequestedPhone(VerificationPurpose purpose, String description) {

        sender.send(PHONE, CODE, purpose);

        verify(smsProvider).send(PHONE, "Your x-sms " + description + " verification code is " + CODE + ".");
        verifyNoMoreInteractions(smsProvider);
    }

    @Test
    void propagateProviderFailure() {

        IllegalStateException failure = new IllegalStateException("SMS delivery failed.");
        doThrow(failure).when(smsProvider).send(eq(PHONE), anyString());

        assertThatThrownBy(() -> sender.send(PHONE, CODE, VerificationPurpose.LOGIN)).isSameAs(failure);
        verify(smsProvider).send(eq(PHONE), anyString());
        verifyNoMoreInteractions(smsProvider);
    }
}
