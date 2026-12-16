package com.lsxuan.sms.interfaces.api.v1.verification;

import com.lsxuan.sms.application.verification.VerificationCodeApplicationService;
import com.lsxuan.sms.interfaces.api.v1.verification.dto.SendVerificationCodeRequest;
import com.lsxuan.sms.interfaces.api.v1.verification.dto.SendVerificationCodeResponse;
import com.lsxuan.sms.interfaces.api.v1.verification.dto.VerifyCodeRequest;
import com.lsxuan.sms.interfaces.api.v1.verification.dto.VerifyCodeResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/sms/verifications")
public class VerificationController {

    private static final int EXPIRES_IN_SECONDS = 300;
    private static final int RETRY_AFTER_SECONDS = 60;

    private final VerificationCodeApplicationService verificationCodeApplicationService;

    public VerificationController(VerificationCodeApplicationService verificationCodeApplicationService) {

        this.verificationCodeApplicationService = verificationCodeApplicationService;
    }

    @PostMapping
    public ResponseEntity<SendVerificationCodeResponse> send(@Valid @RequestBody SendVerificationCodeRequest request) {

        verificationCodeApplicationService.requestVerificationCode(request.phone(), request.purpose());
        return ResponseEntity.ok(
            new SendVerificationCodeResponse(true, "Verification code requested.", EXPIRES_IN_SECONDS,
                RETRY_AFTER_SECONDS));
    }

    @PostMapping("/verify")
    public ResponseEntity<VerifyCodeResponse> verify(@Valid @RequestBody VerifyCodeRequest request) {

        boolean verified =
            verificationCodeApplicationService.verifyCode(request.phone(), request.purpose(), request.code());
        if (!verified) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(new VerifyCodeResponse(false, "Verification code is invalid or unavailable."));
        }

        return ResponseEntity.ok(new VerifyCodeResponse(true, "Verification code verified."));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleInvalidRequest(MethodArgumentNotValidException exception) {

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setProperty("errors", exception.getBindingResult().getFieldErrors().stream()
            .map(error -> Map.of("field", error.getField(), "message", error.getDefaultMessage())).toList());
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadableRequest() {

        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid verification request.");
    }

    @ExceptionHandler(RuntimeException.class)
    ProblemDetail handleApplicationFailure(RuntimeException exception) {

        log.error("Verification request failed ({})", exception.getClass().getSimpleName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
            "The verification request could not be completed.");
    }
}
