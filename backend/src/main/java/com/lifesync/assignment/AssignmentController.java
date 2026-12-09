package com.lifesync.assignment;

import com.lifesync.common.ApiResponse;
import com.lifesync.security.UserPrincipal;
import com.lifesync.assignment.AssignmentDtos.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<List<AssignmentDto>> myAssignments(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return ApiResponse.ok(assignmentService.getMyAssignments(principal.getId(), activeOnly));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<AssignmentDto> accept(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok("Assignment accepted", assignmentService.acceptAssignment(id, principal.getId()));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<AssignmentDto> reject(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody(required = false) RejectAssignmentRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        return ApiResponse.ok("Assignment rejected; automatic reassignment triggered",
                assignmentService.rejectAssignment(id, principal.getId(), reason));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ApiResponse<AssignmentDto> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateAssignmentStatusRequest request
    ) {
        return ApiResponse.ok("Assignment status updated",
                assignmentService.updateStatus(id, principal.getId(), request.status(), request.notes()));
    }
}
