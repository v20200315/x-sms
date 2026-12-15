package com.lsxuan.sms.application.verification;

public interface VerificationCodeHasher {

    String hash(String rawCode);

    boolean matches(String rawCode, String storedHash);
}
