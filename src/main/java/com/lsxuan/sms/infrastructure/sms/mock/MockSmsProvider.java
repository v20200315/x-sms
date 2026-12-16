package com.lsxuan.sms.infrastructure.sms.mock;

import com.lsxuan.sms.infrastructure.sms.SmsProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MockSmsProvider implements SmsProvider {

    @Override
    public void send(String phone, String message) {

        log.info("Mock SMS delivery simulated: phone={}, message={}", phone, message);
    }
}
