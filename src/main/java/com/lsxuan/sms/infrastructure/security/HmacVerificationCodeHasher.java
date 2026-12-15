package com.lsxuan.sms.infrastructure.security;

import com.lsxuan.sms.application.verification.VerificationCodeHasher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Lazy(false)
@Component
public class HmacVerificationCodeHasher implements VerificationCodeHasher {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int KEY_MIN_BYTES = 32;
    private static final int HASH_HEX_LENGTH = 64;
    private static final HexFormat HEX = HexFormat.of();
    private static final Pattern CODE_PATTERN = Pattern.compile("[0-9]{6}");

    private final SecretKeySpec key;

    public HmacVerificationCodeHasher(@Value("${x-sms.security.verification-code.secret:}") String secret) {

        byte[] keyBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < KEY_MIN_BYTES || secret.isBlank()) {
            throw new IllegalArgumentException(
                "Set SMS_VERIFICATION_HMAC_SECRET to a non-blank key of at least 32 UTF-8 bytes.");
        }

        this.key = new SecretKeySpec(keyBytes, ALGORITHM);
    }

    @Override
    public String hash(String rawCode) {

        if (!isValidCode(rawCode)) {
            throw new IllegalArgumentException("Verification code must contain exactly six ASCII digits.");
        }

        return HEX.formatHex(mac(rawCode));
    }

    @Override
    public boolean matches(String rawCode, String storedHash) {

        if (!isValidCode(rawCode) || storedHash == null || storedHash.length() != HASH_HEX_LENGTH) {
            return false;
        }

        byte[] expected;
        try {
            expected = HEX.parseHex(storedHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }

        return MessageDigest.isEqual(mac(rawCode), expected);
    }

    private boolean isValidCode(String rawCode) {

        return rawCode != null && CODE_PATTERN.matcher(rawCode).matches();
    }

    private byte[] mac(String rawCode) {

        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal(rawCode.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not hash verification code.", ex);
        }
    }
}
