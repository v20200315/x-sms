package com.lsxuan.sms.interfaces.api.v1.user;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {

        log.info("call api/v1/users/me");

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("userId", jwt.getSubject());
        user.put("username", jwt.getClaimAsString("preferred_username"));
        user.put("email", jwt.getClaimAsString("email"));
        user.put("issuer", jwt.getIssuer() == null ? null : jwt.getIssuer().toString());
        return user;
    }
}
