package com.lifesync.common;

import com.lifesync.config.AppProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final AppProperties appProperties;

    public HealthController(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok("Rescue Bridge backend is operational", Map.of(
                "status", "UP",
                "timestamp", Instant.now(),
                "geminiConfigured", appProperties.getGemini().isConfigured(),
                "firebaseConfigured", appProperties.getFirebase().isConfigured(),
                "disclaimer", "Rescue Bridge is a community coordination platform and is NOT a substitute for professional emergency services (112/911)."
        ));
    }
}
