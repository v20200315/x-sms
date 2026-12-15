package com.lsxuan.sms.infrastructure.sms;

import com.lsxuan.sms.application.verification.VerificationCodeSender;
import com.lsxuan.sms.domain.verification.VerificationPurpose;
import org.springframework.stereotype.Component;

@Component
public class SmsVerificationCodeSender implements VerificationCodeSender {

    private final SmsProvider smsProvider;

    public SmsVerificationCodeSender(SmsProvider smsProvider) {

        this.smsProvider = smsProvider;
    }

    @Override
    public void send(String phone, String rawCode, VerificationPurpose purpose) {

        String description = switch (purpose) {
            case REGISTRATION -> "registration";
            case LOGIN -> "login";
            case PASSWORD_RESET -> "password reset";
        };
        String message = "Your x-sms %s verification code is %s.".formatted(description, rawCode);

        smsProvider.send(phone, message);
    }
}
