package com.lsxuan.sms.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.StandardEnvironment;

import java.security.MessageDigest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

class HmacVerificationCodeHasherTest {

    private static final String CODE = "000042";
    private static final String OTHER_CODE = "000043";
    private static final String TEST_KEY = "a".repeat(32);
    private static final String EXPECTED_HASH = "6b0d3624ab8b47a27756fb3092197c681a9d6831b788cd201c108bac0ef3894f";
    private static final String SECRET_PROPERTY = "x-sms.security.verification-code.secret";

    private final HmacVerificationCodeHasher hasher = new HmacVerificationCodeHasher(TEST_KEY);

    @Test
    void produceSameHexHmacForSameCodeAndSecret() {

        assertThat(hasher.hash(CODE)).isEqualTo(EXPECTED_HASH);
        assertThat(new HmacVerificationCodeHasher(TEST_KEY).hash(CODE)).isEqualTo(EXPECTED_HASH);
    }

    @Test
    void produceDifferentHashForDifferentCode() {

        assertThat(hasher.hash(OTHER_CODE)).isNotEqualTo(hasher.hash(CODE));
    }

    @Test
    void acceptOnlyMatchingCodeAndSecret() {

        assertThat(hasher.matches(CODE, EXPECTED_HASH)).isTrue();
        assertThat(hasher.matches(OTHER_CODE, EXPECTED_HASH)).isFalse();
        assertThat(new HmacVerificationCodeHasher("b".repeat(32)).matches(CODE, EXPECTED_HASH)).isFalse();
    }

    @Test
    void compareDecodedHashesWithMessageDigestIsEqual() {

        try (MockedStatic<MessageDigest> digest = mockStatic(MessageDigest.class, CALLS_REAL_METHODS)) {
            assertThat(hasher.matches(CODE, EXPECTED_HASH)).isTrue();
            digest.verify(() -> MessageDigest.isEqual(any(byte[].class), any(byte[].class)));
        }
    }

    @ParameterizedTest(name = "invalid code case {index}")
    @NullAndEmptySource
    @ValueSource(strings = {"      ", "12345", "1234567", "12345a", "１２３４５６"})
    void rejectInvalidCodeInput(String invalidCode) {

        assertThatThrownBy(() -> hasher.hash(invalidCode)).isInstanceOf(IllegalArgumentException.class);
        assertThat(hasher.matches(invalidCode, EXPECTED_HASH)).isFalse();
    }

    @Test
    void rejectMalformedStoredHash() {

        assertThat(hasher.matches(CODE, null)).isFalse();
        assertThat(hasher.matches(CODE, "")).isFalse();
        assertThat(hasher.matches(CODE, "abc")).isFalse();
        assertThat(hasher.matches(CODE, "x".repeat(64))).isFalse();
    }

    @Test
    void failStartupWhenSecretIsMissing() {

        contextRunner().run(context -> assertThat(context).getFailure()
            .hasRootCauseInstanceOf(IllegalArgumentException.class));
    }

    @Test
    void failStartupWhenSecretIsBlankOrTooShort() {

        for (String invalidSecret : new String[] {" ".repeat(32), "short-key"}) {
            contextRunner().withPropertyValues(SECRET_PROPERTY + "=" + invalidSecret)
                .run(context -> assertThat(context).getFailure()
                    .hasRootCauseInstanceOf(IllegalArgumentException.class));
        }
    }

    private ApplicationContextRunner contextRunner() {

        return new ApplicationContextRunner().withUserConfiguration(HmacVerificationCodeHasher.class)
            .withInitializer(context -> {
                var sources = context.getEnvironment().getPropertySources();
                sources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
                sources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
            });
    }
}
