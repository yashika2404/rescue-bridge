package com.lifesync.blooddonor;

import com.lifesync.blooddonor.BloodDonorDtos.*;
import com.lifesync.common.ApiResponse;
import com.lifesync.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/blood-donors")
public class BloodDonorController {

    private final BloodDonorService bloodDonorService;

    public BloodDonorController(BloodDonorService bloodDonorService) {
        this.bloodDonorService = bloodDonorService;
    }

    @PostMapping("/profile")
    public ApiResponse<DonorSearchResultDto> upsertProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RegisterDonorRequest request
    ) {
        return ApiResponse.ok("Blood donor profile saved",
                bloodDonorService.upsertMyDonorProfile(principal.getId(), request));
    }

    @GetMapping("/profile/me")
    public ApiResponse<DonorSearchResultDto> myProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(bloodDonorService.getMyDonorProfile(principal.getId()));
    }

    @GetMapping("/search")
    public ApiResponse<List<DonorSearchResultDto>> search(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String bloodGroup,
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(defaultValue = "25") double radiusKm
    ) {
        return ApiResponse.ok(bloodDonorService.searchNearbyDonors(
                bloodGroup, latitude, longitude, radiusKm, principal.getId()));
    }

    @PostMapping("/requests")
    public ResponseEntity<ApiResponse<BloodRequestResponseDto>> createRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateBloodRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Blood request submitted",
                        bloodDonorService.createBloodRequest(principal.getId(), request)));
    }

    @GetMapping("/requests/my")
    public ApiResponse<List<BloodRequestResponseDto>> myRequests(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(bloodDonorService.getMyOutgoingRequests(principal.getId()));
    }

    @GetMapping("/requests/incoming")
    public ApiResponse<List<BloodRequestResponseDto>> incomingRequests(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(bloodDonorService.getIncomingRequestsForDonor(principal.getId()));
    }

    @PatchMapping("/requests/{id}/respond")
    public ApiResponse<BloodRequestResponseDto> respond(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam BloodRequestStatus decision
    ) {
        return ApiResponse.ok("Blood request updated",
                bloodDonorService.respondToBloodRequest(id, principal.getId(), decision));
    }
}
