package com.lifesync.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifesync.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class GeminiAiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiAiService.class);
    private static final String SAFETY_DISCLAIMER =
            "AI assistance is advisory only. It never diagnoses medical conditions, prescribes treatment, or replaces professional emergency dispatch (112/911).";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    public GeminiAiService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    public record EmergencyAnalysisResult(
            String suggestedCategoryCode,
            List<String> extractedRequirements,
            String conciseSummary,
            String aiProvider,
            String disclaimer
    ) {}

    public EmergencyAnalysisResult analyzeEmergencyDescription(String title, String description) {
        String combined = ((title != null ? title : "") + " " + (description != null ? description : "")).trim();
        if (appProperties.getGemini().isConfigured() && !combined.isBlank()) {
            try {
                String prompt = """
                        You are a community emergency coordination classifier.
                        Do NOT give medical diagnoses, treatment prescriptions, or final severity overrides.
                        Given this citizen report: "%s"
                        Return ONLY compact JSON with keys:
                        - suggestedCategoryCode: one of [MEDICAL_EMERGENCY, ROAD_ACCIDENT, BLOOD_REQUIREMENT, EMERGENCY_TRANSPORT, DISASTER_ASSISTANCE, FIRST_AID_ASSISTANCE, GENERAL_COMMUNITY_HELP]
                        - extractedRequirements: array of 2-4 short operational support keywords (e.g. "First Aid", "Wheelchair transport")
                        - conciseSummary: 1-2 sentence neutral operational summary for volunteers.
                        """.formatted(combined.replace("\"", "'"));

                String raw = callGemini(prompt);
                String cleaned = extractJsonObject(raw);
                JsonNode node = objectMapper.readTree(cleaned);
                List<String> reqs = new ArrayList<>();
                if (node.has("extractedRequirements") && node.get("extractedRequirements").isArray()) {
                    node.get("extractedRequirements").forEach(item -> reqs.add(item.asText()));
                }
                return new EmergencyAnalysisResult(
                        node.path("suggestedCategoryCode").asText("GENERAL_COMMUNITY_HELP"),
                        reqs,
                        node.path("conciseSummary").asText(fallbackSummary(combined)),
                        "gemini:" + appProperties.getGemini().getModel(),
                        SAFETY_DISCLAIMER
                );
            } catch (Exception ex) {
                log.warn("Gemini AI call failed, using deterministic fallback: {}", ex.getMessage());
            }
        }
        return ruleBasedFallback(combined);
    }

    public Map<String, Object> summarizeTrends(Map<String, Object> realMetrics) {
        if (appProperties.getGemini().isConfigured()) {
            try {
                String prompt = """
                        Summarize these real Rescue Bridge emergency response metrics into 3 brief operational observations without inventing any numbers:
                        %s
                        """.formatted(objectMapper.writeValueAsString(realMetrics));
                String text = callGemini(prompt);
                return Map.of(
                        "summary", text,
                        "aiProvider", "gemini:" + appProperties.getGemini().getModel(),
                        "disclaimer", SAFETY_DISCLAIMER
                );
            } catch (Exception ex) {
                log.warn("Gemini trend summary failed, using fallback: {}", ex.getMessage());
            }
        }
        return Map.of(
                "summary", "Automated trend summary is running in offline rule-based mode (configure GEMINI_API_KEY for generative insights). All displayed metrics reflect live database records.",
                "aiProvider", "rule-based-fallback",
                "disclaimer", SAFETY_DISCLAIMER
        );
    }

    private String callGemini(String prompt) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + appProperties.getGemini().getModel()
                + ":generateContent?key=" + appProperties.getGemini().getApiKey();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
        );

        ResponseEntity<String> response = restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
        JsonNode root = objectMapper.readTree(response.getBody());
        return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
    }

    private String extractJsonObject(String raw) {
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return raw.substring(start, end + 1);
        }
        return raw;
    }

    private EmergencyAnalysisResult ruleBasedFallback(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        String category = "GENERAL_COMMUNITY_HELP";
        List<String> reqs = new ArrayList<>();

        if (lower.contains("blood") || lower.contains("donor") || lower.contains("platelet") || lower.contains("plasma")) {
            category = "BLOOD_REQUIREMENT";
            reqs.add("Blood Donor Mobilization");
            reqs.add("Hospital Coordination");
        } else if (lower.contains("accident") || lower.contains("crash") || lower.contains("collision") || lower.contains("highway")) {
            category = "ROAD_ACCIDENT";
            reqs.add("Trauma Scene Support");
            reqs.add("Traffic Safety & First Aid");
        } else if (lower.contains("transport") || lower.contains("ride") || lower.contains("wheelchair") || lower.contains("pickup")) {
            category = "EMERGENCY_TRANSPORT";
            reqs.add("Community Vehicle");
            reqs.add("Patient Mobility Support");
        } else if (lower.contains("flood") || lower.contains("fire") || lower.contains("earthquake") || lower.contains("storm") || lower.contains("trapped")) {
            category = "DISASTER_ASSISTANCE";
            reqs.add("Evacuation & Rescue Support");
            reqs.add("Relief Coordination");
        } else if (lower.contains("bleeding") || lower.contains("cut") || lower.contains("burn") || lower.contains("sprain") || lower.contains("first aid") || lower.contains("cpr")) {
            category = "FIRST_AID_ASSISTANCE";
            reqs.add("First Aid Kit");
            reqs.add("CPR / Wound Stabilization");
        } else if (lower.contains("unconscious") || lower.contains("chest") || lower.contains("breathing") || lower.contains("seizure") || lower.contains("medical") || lower.contains("faint")) {
            category = "MEDICAL_EMERGENCY";
            reqs.add("Immediate Responder Presence");
            reqs.add("Professional EMS 112/911 Alert");
        } else {
            reqs.add("Community Volunteer Support");
            reqs.add("Local Coordination");
        }

        return new EmergencyAnalysisResult(
                category,
                reqs,
                fallbackSummary(text),
                "rule-based-fallback",
                SAFETY_DISCLAIMER
        );
    }

    private String fallbackSummary(String text) {
        if (text == null || text.isBlank()) return "Community assistance request logged for volunteer coordination.";
        String trimmed = text.trim();
        return trimmed.length() <= 180 ? trimmed : trimmed.substring(0, 177) + "...";
    }
}
