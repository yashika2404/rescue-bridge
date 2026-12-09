package com.lifesync.analytics;

import com.lifesync.analytics.AnalyticsDtos.AdminDashboardMetricsDto;
import com.lifesync.assignment.AssignmentDtos.AssignmentDto;
import com.lifesync.assignment.AssignmentService;
import com.lifesync.common.ApiResponse;
import com.lifesync.emergency.*;
import com.lifesync.emergency.EmergencyDtos.*;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.security.UserPrincipal;
import com.lifesync.user.*;
import com.lifesync.volunteer.VerificationStatus;
import com.lifesync.volunteer.VolunteerDtos.VerifyVolunteerRequest;
import com.lifesync.volunteer.VolunteerDtos.VolunteerProfileDto;
import com.lifesync.volunteer.VolunteerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AnalyticsService analyticsService;
    private final UserRepository userRepository;
    private final VolunteerService volunteerService;
    private final EmergencyService emergencyService;
    private final EmergencyCategoryService categoryService;
    private final AssignmentService assignmentService;
    private final AuditService auditService;

    public AdminController(
            AnalyticsService analyticsService,
            UserRepository userRepository,
            VolunteerService volunteerService,
            EmergencyService emergencyService,
            EmergencyCategoryService categoryService,
            AssignmentService assignmentService,
            AuditService auditService
    ) {
        this.analyticsService = analyticsService;
        this.userRepository = userRepository;
        this.volunteerService = volunteerService;
        this.emergencyService = emergencyService;
        this.categoryService = categoryService;
        this.assignmentService = assignmentService;
        this.auditService = auditService;
    }

    @GetMapping("/analytics")
    public ApiResponse<AdminDashboardMetricsDto> analytics() {
        return ApiResponse.ok(analyticsService.getDashboardMetrics());
    }

    @GetMapping("/users")
    public ApiResponse<Page<UserDto>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100));
        Page<User> users = role != null
                ? userRepository.findByRole(role, pageable)
                : userRepository.findAll(pageable);
        return ApiResponse.ok(users.map(UserDto::from));
    }

    @PatchMapping("/users/{userId}/status")
    public ApiResponse<UserDto> updateUserStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId,
            @RequestParam AccountStatus status
    ) {
        if (principal.getId().equals(userId)) {
            throw new BadRequestException("Administrators cannot suspend their own active account.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setAccountStatus(status);
        User saved = userRepository.save(user);

        User admin = userRepository.findById(principal.getId()).orElse(null);
        auditService.log(admin, "USER_ACCOUNT_" + status.name(), "USER", saved.getId(),
                "Set account status to " + status);
        return ApiResponse.ok("Account status updated to " + status, UserDto.from(saved));
    }

    @GetMapping("/volunteers")
    public ApiResponse<Page<VolunteerProfileDto>> listVolunteers(
            @RequestParam(required = false) VerificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(volunteerService.listVolunteers(status, PageRequest.of(page, Math.min(size, 100))));
    }

    @PatchMapping("/volunteers/{volunteerProfileId}/verify")
    public ApiResponse<VolunteerProfileDto> verifyVolunteer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long volunteerProfileId,
            @Valid @RequestBody VerifyVolunteerRequest request
    ) {
        return ApiResponse.ok("Volunteer verification updated",
                volunteerService.verifyVolunteer(volunteerProfileId, principal.getId(), request));
    }

    @GetMapping("/emergencies")
    public ApiResponse<Page<EmergencyDto>> listEmergencies(
            @RequestParam(required = false) EmergencyStatus status,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) EmergencySeverity severity,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(emergencyService.searchEmergencies(
                status, categoryCode, severity, search, PageRequest.of(page, Math.min(size, 100))));
    }

    @PatchMapping("/emergencies/{id}/status")
    public ApiResponse<EmergencyDetailDto> overrideEmergencyStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmergencyStatusRequest request
    ) {
        return ApiResponse.ok("Emergency status updated",
                emergencyService.adminUpdateStatus(id, principal.getId(), request));
    }

    @PostMapping("/emergencies/{id}/rematch")
    public ApiResponse<EmergencyDetailDto> rematchEmergency(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok("Volunteer rematch triggered",
                emergencyService.triggerManualRematch(id, principal.getId()));
    }

    @GetMapping("/emergencies/{id}/candidates")
    public ApiResponse<List<AdminCandidateVolunteerDto>> listCandidateVolunteers(@PathVariable Long id) {
        return ApiResponse.ok(emergencyService.getAdminCandidatesForEmergency(id));
    }

    @PostMapping("/emergencies/{id}/assign")
    public ApiResponse<EmergencyDetailDto> manualAssignEmergency(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ManualAssignRequest request
    ) {
        return ApiResponse.ok("Volunteer manually assigned",
                emergencyService.adminManualAssign(id, principal.getId(), request));
    }

    @GetMapping("/categories")
    public ApiResponse<List<EmergencyCategoryDto>> listAllCategories() {
        return ApiResponse.ok(categoryService.getAllCategories());
    }

    @PostMapping("/categories")
    public ApiResponse<EmergencyCategoryDto> createCategory(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        return ApiResponse.ok("Category created", categoryService.createCategory(principal.getId(), request));
    }

    @PatchMapping("/categories/{id}/toggle")
    public ApiResponse<EmergencyCategoryDto> toggleCategory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ApiResponse.ok("Category updated", categoryService.toggleCategory(principal.getId(), id, active));
    }

    @GetMapping("/assignments")
    public ApiResponse<Page<AssignmentDto>> listAssignments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(assignmentService.getAllAssignments(PageRequest.of(page, Math.min(size, 100))));
    }

    @GetMapping("/audit-logs")
    public ApiResponse<Page<AuditLog>> auditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return ApiResponse.ok(auditService.getRecentLogs(PageRequest.of(page, Math.min(size, 100))));
    }
}
