package com.lsxuan.sms.application.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.security.SecureRandom;

import static org.assertj.core.api.Assertions.assertThat;

class VerificationCodeGeneratorTest {

    @Test
    void generateSixAsciiDigits() {

        assertThat(new VerificationCodeGenerator().generate()).matches("[0-9]{6}");
    }

    @ParameterizedTest
    @CsvSource({"0, 000000", "42, 000042", "999999, 999999"})
    void preserveSixDigitFormat(int randomValue, String expected) {

        SecureRandom random = new SecureRandom() {
            @Override
            public int nextInt(int bound) {

                assertThat(bound).isEqualTo(1_000_000);
                return randomValue;
            }
        };

        assertThat(new VerificationCodeGenerator(random).generate()).isEqualTo(expected);
    }
}
