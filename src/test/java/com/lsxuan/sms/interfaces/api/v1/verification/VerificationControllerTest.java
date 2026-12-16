package com.lsxuan.sms.interfaces.api.v1.verification;

import com.lsxuan.sms.application.verification.VerificationCodeApplicationService;
import com.lsxuan.sms.domain.verification.VerificationPurpose;
import com.lsxuan.sms.infrastructure.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(VerificationController.class)
@Import(SecurityConfig.class)
class VerificationControllerTest {

    private static final String BASE_PATH = "/api/v1/sms/verifications";
    private static final String VERIFY_PATH = BASE_PATH + "/verify";
    private static final String PHONE = "13800138000";
    private static final String CODE = "000042";
    private static final String TOKEN = "test-token";
    private static final VerificationPurpose PURPOSE = VerificationPurpose.REGISTRATION;

    private static final String SEND_BODY = """
        {"phone":"13800138000","purpose":"REGISTRATION"}
        """;
    private static final String VERIFY_BODY = """
        {"phone":"13800138000","purpose":"REGISTRATION","code":"000042"}
        """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VerificationCodeApplicationService service;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void requestCodeSuccessfully() throws Exception {

        mockMvc.perform(jsonPost(BASE_PATH, SEND_BODY)).andExpect(status().isOk()).andExpect(content().json("""
            {"success":true,"message":"Verification code requested.","expiresIn":300,"retryAfter":60}
            """, STRICT));

        verify(service).requestVerificationCode(PHONE, PURPOSE);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        {"phone":"123","purpose":"REGISTRATION"}|phone|Phone must be a valid Chinese mobile number.
        {"phone":"13800138000"}|purpose|Purpose cannot be empty.
        {"purpose":"REGISTRATION"}|phone|Phone must be a valid Chinese mobile number.
        """)
    void rejectInvalidSendField(String body, String field, String message) throws Exception {

        mockMvc.perform(jsonPost(BASE_PATH, body)).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value(field))
            .andExpect(jsonPath("$.errors[0].message").value(message));

        verifyNoInteractions(service);
    }

    @Test
    void rejectUnreadableSendRequest() throws Exception {

        mockMvc.perform(jsonPost(BASE_PATH, "{\"phone\":\"13800138000\",\"purpose\":\"UNKNOWN\"}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Invalid verification request."));

        verifyNoInteractions(service);
    }

    @Test
    void verifyCodeSuccessfully() throws Exception {

        when(service.verifyCode(PHONE, PURPOSE, CODE)).thenReturn(true);

        mockMvc.perform(jsonPost(VERIFY_PATH, VERIFY_BODY)).andExpect(status().isOk()).andExpect(content().json("""
            {"success":true,"message":"Verification code verified."}
            """, STRICT));

        verify(service).verifyCode(PHONE, PURPOSE, CODE);
    }

    @Test
    void rejectIncorrectOrUnavailableCode() throws Exception {

        when(service.verifyCode(PHONE, PURPOSE, CODE)).thenReturn(false);

        mockMvc.perform(jsonPost(VERIFY_PATH, VERIFY_BODY)).andExpect(status().is(422)).andExpect(content().json("""
            {"success":false,"message":"Verification code is invalid or unavailable."}
            """, STRICT));

        verify(service).verifyCode(PHONE, PURPOSE, CODE);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        {"phone":"13800138000","purpose":"REGISTRATION","code":"12345"}|code|Code must contain exactly six digits.
        {"phone":"13800138000","purpose":"REGISTRATION","code":"12345x"}|code|Code must contain exactly six digits.
        {"phone":"13800138000","purpose":"REGISTRATION"}|code|Code must contain exactly six digits.
        {"phone":"123","purpose":"REGISTRATION","code":"000042"}|phone|Phone must be a valid Chinese mobile number.
        {"phone":"13800138000","code":"000042"}|purpose|Purpose cannot be empty.
        """)
    void rejectInvalidVerifyField(String body, String field, String message) throws Exception {

        mockMvc.perform(jsonPost(VERIFY_PATH, body)).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value(field))
            .andExpect(jsonPath("$.errors[0].message").value(message));

        verifyNoInteractions(service);
    }

    @Test
    void hideInternalApplicationFailureDetails() throws Exception {

        String internalMessage = "Provider failed for internal message";
        doThrow(new IllegalStateException(internalMessage)).when(service).requestVerificationCode(PHONE, PURPOSE);

        mockMvc.perform(jsonPost(BASE_PATH, SEND_BODY)).andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.detail").value("The verification request could not be completed."))
            .andExpect(content().string(not(containsString(internalMessage))));
    }

    @Test
    void allowAnonymousVerificationRequests() throws Exception {

        when(service.verifyCode(PHONE, PURPOSE, CODE)).thenReturn(true);

        mockMvc.perform(jsonPost(BASE_PATH, SEND_BODY)).andExpect(status().isOk());
        mockMvc.perform(jsonPost(VERIFY_PATH, VERIFY_BODY)).andExpect(status().isOk());

        verify(service).requestVerificationCode(PHONE, PURPOSE);
        verify(service).verifyCode(PHONE, PURPOSE, CODE);
    }

    @Test
    void rejectInvalidBearerToken() throws Exception {

        when(jwtDecoder.decode(TOKEN)).thenThrow(new BadJwtException("Invalid JWT."));

        mockMvc.perform(postWithToken(BASE_PATH, SEND_BODY)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    private static MockHttpServletRequestBuilder jsonPost(String path, String body) {

        return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder postWithToken(String path, String body) {

        return post(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN).contentType(MediaType.APPLICATION_JSON)
            .content(body);
    }
}
