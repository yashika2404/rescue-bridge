package com.lifesync.emergency;

import com.lifesync.common.ApiResponse;
import com.lifesync.emergency.EmergencyDtos.*;
import com.lifesync.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/emergencies")
public class EmergencyController {

    private final EmergencyService emergencyService;

    public EmergencyController(EmergencyService emergencyService) {
        this.emergencyService = emergencyService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EmergencyDetailDto>> report(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateEmergencyRequest request
    ) {
        EmergencyDetailDto detail = emergencyService.reportEmergency(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Emergency reported and matching initiated", detail));
    }

    @GetMapping("/duplicates-check")
    public ApiResponse<List<DuplicateCandidateDto>> checkDuplicates(
            @RequestParam String categoryCode,
            @RequestParam double latitude,
            @RequestParam double longitude
    ) {
        return ApiResponse.ok(emergencyService.findPotentialDuplicates(categoryCode, latitude, longitude));
    }

    @GetMapping("/my")
    public ApiResponse<Page<EmergencyDto>> myEmergencies(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(emergencyService.getMyEmergencies(
                principal.getId(), PageRequest.of(page, Math.min(size, 100))));
    }

    @GetMapping("/nearby")
    public ApiResponse<List<NearbyEmergencyPinDto>> nearby(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double radiusKm
    ) {
        return ApiResponse.ok(emergencyService.getNearbyActivePins(latitude, longitude, radiusKm));
    }

    @GetMapping("/{id}")
    public ApiResponse<EmergencyDetailDto> detail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok(emergencyService.getEmergencyDetail(id, principal));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<EmergencyDetailDto> cancel(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody(required = false) UpdateEmergencyStatusRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        return ApiResponse.ok("Emergency cancelled", emergencyService.cancelEmergency(id, principal, reason));
    }
}
