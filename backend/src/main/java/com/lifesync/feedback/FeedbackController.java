package com.lifesync.feedback;

import com.lifesync.common.ApiResponse;
import com.lifesync.feedback.FeedbackService.FeedbackDto;
import com.lifesync.feedback.FeedbackService.SubmitFeedbackRequest;
import com.lifesync.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FeedbackDto>> submit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SubmitFeedbackRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Feedback submitted. Thank you!",
                        feedbackService.submitFeedback(principal.getId(), request)));
    }

    @GetMapping("/emergency/{emergencyId}")
    public ApiResponse<List<FeedbackDto>> forEmergency(@PathVariable Long emergencyId) {
        return ApiResponse.ok(feedbackService.getForEmergency(emergencyId));
    }
}
