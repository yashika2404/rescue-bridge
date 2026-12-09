package com.lifesync.ai;

import com.lifesync.common.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GeminiAiService geminiAiService;

    public AiController(GeminiAiService geminiAiService) {
        this.geminiAiService = geminiAiService;
    }

    public record AnalyzeRequest(String title, @NotBlank String description) {}

    @PostMapping("/analyze-emergency")
    public ApiResponse<GeminiAiService.EmergencyAnalysisResult> analyzeEmergency(@RequestBody AnalyzeRequest request) {
        return ApiResponse.ok(geminiAiService.analyzeEmergencyDescription(request.title(), request.description()));
    }

    @PostMapping("/summarize-trends")
    public ApiResponse<Map<String, Object>> summarizeTrends(@RequestBody Map<String, Object> metrics) {
        return ApiResponse.ok(geminiAiService.summarizeTrends(metrics));
    }
}
