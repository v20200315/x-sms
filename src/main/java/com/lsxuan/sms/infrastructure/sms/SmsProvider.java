package com.lsxuan.sms.infrastructure.sms;

public interface SmsProvider {

    void send(String phone, String message);
}
