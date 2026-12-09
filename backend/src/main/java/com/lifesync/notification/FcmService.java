package com.lifesync.notification;

import com.lifesync.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class FcmService {

    private static final Logger log = LoggerFactory.getLogger(FcmService.class);
    private static final String FCM_LEGACY_ENDPOINT = "https://fcm.googleapis.com/fcm/send";

    private final AppProperties appProperties;
    private final RestTemplate restTemplate = new RestTemplate();

    public FcmService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Async
    public void sendPushIfConfigured(String fcmToken, String title, String body, String actionUrl) {
        if (!appProperties.getFirebase().isConfigured() || fcmToken == null || fcmToken.isBlank()) {
            return;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "key=" + appProperties.getFirebase().getServerKey());

            Map<String, Object> payload = Map.of(
                    "to", fcmToken,
                    "notification", Map.of("title", title, "body", body),
                    "data", Map.of("actionUrl", actionUrl != null ? actionUrl : "/notifications")
            );
            restTemplate.postForEntity(FCM_LEGACY_ENDPOINT, new HttpEntity<>(payload, headers), String.class);
        } catch (Exception ex) {
            log.warn("FCM push delivery skipped due to error: {}", ex.getMessage());
        }
    }
}
