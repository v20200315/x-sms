package com.lsxuan.sms.interfaces.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of("application", "x-sms", "status", "UP", "message", "FINANCE service is running");
    }
}
