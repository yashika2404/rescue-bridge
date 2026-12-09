package com.lifesync.transport;

import com.lifesync.common.ApiResponse;
import com.lifesync.security.UserPrincipal;
import com.lifesync.transport.TransportDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transport")
public class TransportController {

    private final TransportService transportService;

    public TransportController(TransportService transportService) {
        this.transportService = transportService;
    }

    @GetMapping("/drivers")
    public ApiResponse<List<VolunteerDriverDto>> availableDrivers(
            @RequestParam double pickupLat,
            @RequestParam double pickupLng
    ) {
        return ApiResponse.ok(transportService.findAvailableDrivers(pickupLat, pickupLng));
    }

    @PostMapping("/requests")
    public ResponseEntity<ApiResponse<TransportRequestDto>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateTransportRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Transport request created",
                        transportService.createTransportRequest(principal.getId(), request)));
    }

    @GetMapping("/requests/my")
    public ApiResponse<List<TransportRequestDto>> myRequests(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(transportService.getMyRequests(principal.getId()));
    }

    @GetMapping("/requests/assigned")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<List<TransportRequestDto>> assignedJobs(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(transportService.getVolunteerTransportJobs(principal.getId()));
    }

    @GetMapping("/requests/open")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<List<TransportRequestDto>> openRequests() {
        return ApiResponse.ok(transportService.getOpenTransportRequests());
    }

    @PatchMapping("/requests/{id}/status")
    public ApiResponse<TransportRequestDto> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam TransportStatus status
    ) {
        return ApiResponse.ok("Transport status updated",
                transportService.updateTransportStatus(id, principal.getId(), status));
    }
}
