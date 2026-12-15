package com.lsxuan.sms.infrastructure.sms.mock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class MockSmsProviderTest {

    @Test
    void logSimulatedDeliveryWithoutExposingMessage(CapturedOutput output) {

        String phone = "13800138000";
        String code = "000042";
        String message = "Your verification code is " + code + ".";

        new MockSmsProvider().send(phone, message);

        String log = output.getAll();
        assertThat(log.contains(code) || log.contains("Your verification code")).isFalse();
        assertThat(log).contains("Mock SMS delivery simulated", "phone=" + phone, "message=[masked]");
    }
}
