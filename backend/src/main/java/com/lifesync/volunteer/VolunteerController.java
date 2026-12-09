package com.lifesync.volunteer;

import com.lifesync.common.ApiResponse;
import com.lifesync.security.UserPrincipal;
import com.lifesync.volunteer.VolunteerDtos.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/volunteers")
public class VolunteerController {

    private final VolunteerService volunteerService;

    public VolunteerController(VolunteerService volunteerService) {
        this.volunteerService = volunteerService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<VolunteerProfileDto> myProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(volunteerService.getMyProfile(principal.getId()));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<VolunteerProfileDto> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateVolunteerProfileRequest request
    ) {
        return ApiResponse.ok("Volunteer profile updated",
                volunteerService.updateMyProfile(principal.getId(), request));
    }

    @PutMapping("/me/availability")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<VolunteerProfileDto> updateAvailability(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateAvailabilityRequest request
    ) {
        return ApiResponse.ok("Availability updated",
                volunteerService.updateAvailability(principal.getId(), request));
    }
}
