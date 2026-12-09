package com.lifesync.emergency;

import com.lifesync.ai.GeminiAiService;
import com.lifesync.analytics.AuditService;
import com.lifesync.assignment.*;
import com.lifesync.assignment.AssignmentDtos.AssignmentDto;
import com.lifesync.assignment.AssignmentDtos.AssignmentHistoryDto;
import com.lifesync.common.GeoUtils;
import com.lifesync.config.AppProperties;
import com.lifesync.emergency.EmergencyDtos.*;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.matching.VolunteerMatchingService;
import com.lifesync.notification.NotificationService;
import com.lifesync.notification.NotificationType;
import com.lifesync.security.UserPrincipal;
import com.lifesync.user.Role;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.VolunteerProfile;
import com.lifesync.volunteer.VolunteerProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class EmergencyService {

    private static final List<EmergencyStatus> TERMINAL_STATUSES =
            List.of(EmergencyStatus.RESOLVED, EmergencyStatus.CANCELLED);

    private final EmergencyRepository emergencyRepository;
    private final EmergencyCategoryRepository categoryRepository;
    private final EmergencyLogRepository emergencyLogRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentHistoryRepository assignmentHistoryRepository;
    private final UserRepository userRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final VolunteerMatchingService matchingService;
    private final NotificationService notificationService;
    private final GeminiAiService geminiAiService;
    private final AuditService auditService;
    private final AppProperties appProperties;

    public EmergencyService(
            EmergencyRepository emergencyRepository,
            EmergencyCategoryRepository categoryRepository,
            EmergencyLogRepository emergencyLogRepository,
            AssignmentRepository assignmentRepository,
            AssignmentHistoryRepository assignmentHistoryRepository,
            UserRepository userRepository,
            VolunteerProfileRepository volunteerProfileRepository,
            VolunteerMatchingService matchingService,
            NotificationService notificationService,
            GeminiAiService geminiAiService,
            AuditService auditService,
            AppProperties appProperties
    ) {
        this.emergencyRepository = emergencyRepository;
        this.categoryRepository = categoryRepository;
        this.emergencyLogRepository = emergencyLogRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentHistoryRepository = assignmentHistoryRepository;
        this.userRepository = userRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.matchingService = matchingService;
        this.notificationService = notificationService;
        this.geminiAiService = geminiAiService;
        this.auditService = auditService;
        this.appProperties = appProperties;
    }

    public List<DuplicateCandidateDto> findPotentialDuplicates(String categoryCode, double lat, double lng) {
        Optional<EmergencyCategory> catOpt = categoryRepository.findByCodeIgnoreCase(categoryCode);
        if (catOpt.isEmpty()) return List.of();

        Instant since = Instant.now().minus(appProperties.getEmergency().getDuplicateWindowMinutes(), ChronoUnit.MINUTES);
        double maxMeters = appProperties.getEmergency().getDuplicateRadiusMeters();

        List<Emergency> recent = emergencyRepository.findRecentByCategoryAndNotStatus(
                catOpt.get().getId(), since, TERMINAL_STATUSES);

        return recent.stream()
                .map(e -> new DuplicateCandidateDto(
                        e.getId(),
                        e.getEmergencyCode(),
                        e.getTitle(),
                        e.getStatus(),
                        Math.round(GeoUtils.distanceMeters(lat, lng, e.getLatitude(), e.getLongitude()) * 10.0) / 10.0,
                        e.getCreatedAt()
                ))
                .filter(d -> d.distanceMeters() <= maxMeters)
                .toList();
    }

    @Transactional
    public EmergencyDetailDto reportEmergency(Long reporterUserId, CreateEmergencyRequest req) {
        User reporter = userRepository.findById(reporterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        EmergencyCategory category = categoryRepository.findByCodeIgnoreCase(req.categoryCode())
                .filter(EmergencyCategory::isActive)
                .orElseThrow(() -> new BadRequestException("Invalid or inactive emergency category: " + req.categoryCode()));

        List<DuplicateCandidateDto> duplicates = findPotentialDuplicates(
                category.getCode(), req.latitude(), req.longitude());

        Emergency emergency = new Emergency();
        emergency.setEmergencyCode("LS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        emergency.setReporter(reporter);
        emergency.setCategory(category);
        emergency.setTitle(req.title().trim());
        emergency.setDescription(req.description().trim());
        emergency.setSeverity(req.severity() != null ? req.severity() : category.getDefaultSeverity());
        emergency.setLatitude(req.latitude());
        emergency.setLongitude(req.longitude());
        emergency.setAddress(req.address().trim());
        emergency.setArea(req.area() != null && !req.area().isBlank() ? req.area().trim() : reporter.getCity());
        emergency.setImageUrl(req.imageUrl());
        emergency.setStatus(EmergencyStatus.REPORTED);

        if (!duplicates.isEmpty()) {
            emergency.setPossibleDuplicateOfId(duplicates.get(0).id());
        }

        GeminiAiService.EmergencyAnalysisResult ai = geminiAiService.analyzeEmergencyDescription(
                req.title(), req.description());
        emergency.setAiSummary(ai.conciseSummary());

        Emergency saved = emergencyRepository.save(emergency);

        EmergencyLog reportedLog = new EmergencyLog();
        reportedLog.setEmergency(saved);
        reportedLog.setActorUser(reporter);
        reportedLog.setEventType("EMERGENCY_REPORTED");
        reportedLog.setNewStatus(EmergencyStatus.REPORTED);
        reportedLog.setDetails("Emergency reported in category " + category.getName()
                + (saved.getPossibleDuplicateOfId() != null
                   ? " (flagged as possible duplicate of emergency #" + saved.getPossibleDuplicateOfId() + ")"
                   : ""));
        emergencyLogRepository.save(reportedLog);

        notificationService.notifyUser(
                reporter,
                "Emergency Report Received: " + saved.getEmergencyCode(),
                "Your request has been logged. Matching nearby verified volunteers now. For life-threatening situations, please also call 112/911.",
                NotificationType.EMERGENCY_REPORTED,
                "EMERGENCY",
                saved.getId(),
                "/emergencies/" + saved.getId()
        );

        if (saved.getSeverity() == EmergencySeverity.CRITICAL) {
            notificationService.notifyAdmins(
                    "Critical Emergency Reported: " + saved.getEmergencyCode(),
                    saved.getTitle() + " at " + saved.getAddress(),
                    NotificationType.EMERGENCY_REPORTED,
                    "EMERGENCY",
                    saved.getId(),
                    "/emergencies/" + saved.getId()
            );
        }

        auditService.log(reporter, "EMERGENCY_REPORTED", "EMERGENCY", saved.getId(),
                "Reported " + saved.getEmergencyCode() + " (" + category.getCode() + ")");

        // Trigger Intelligent Volunteer Matching Engine
        matchingService.assignBestVolunteer(saved, reporter, false);

        return buildDetailDto(emergencyRepository.findById(saved.getId()).orElse(saved));
    }

    public Page<EmergencyDto> getMyEmergencies(Long userId, Pageable pageable) {
        return emergencyRepository.findByReporterIdOrderByCreatedAtDesc(userId, pageable)
                .map(EmergencyDto::from);
    }

    public List<NearbyEmergencyPinDto> getNearbyActivePins(Double lat, Double lng, Double radiusKm) {
        double maxKm = radiusKm != null && radiusKm > 0 ? radiusKm : 50.0;
        return emergencyRepository.findByStatusNotIn(TERMINAL_STATUSES).stream()
                .filter(e -> lat == null || lng == null
                        || GeoUtils.distanceKm(lat, lng, e.getLatitude(), e.getLongitude()) <= maxKm)
                .map(NearbyEmergencyPinDto::from)
                .toList();
    }

    public Page<EmergencyDto> searchEmergencies(
            EmergencyStatus status, String categoryCode, EmergencySeverity severity, String search, Pageable pageable) {
        String cleanSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        String cleanCat = (categoryCode != null && !categoryCode.isBlank()) ? categoryCode.trim() : null;
        return emergencyRepository.searchEmergencies(status, cleanCat, severity, cleanSearch, pageable)
                .map(EmergencyDto::from);
    }

    public EmergencyDetailDto getEmergencyDetail(Long id, UserPrincipal principal) {
        Emergency emergency = emergencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency not found."));

        boolean isAdmin = principal.getRole() == Role.ADMIN;
        boolean isReporter = emergency.getReporter().getId().equals(principal.getId());
        boolean isAssignedVolunteer = principal.getRole() == Role.VOLUNTEER
                && assignmentRepository.findByEmergencyIdOrderByAttemptNumberDesc(id).stream()
                .anyMatch(a -> a.getVolunteerProfile().getUser().getId().equals(principal.getId()));

        if (!isAdmin && !isReporter && !isAssignedVolunteer) {
            throw new AccessDeniedException("You do not have access to this emergency record.");
        }
        return buildDetailDto(emergency);
    }

    @Transactional
    public EmergencyDetailDto cancelEmergency(Long id, UserPrincipal principal, String reason) {
        Emergency emergency = emergencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency not found."));

        boolean isAdmin = principal.getRole() == Role.ADMIN;
        boolean isReporter = emergency.getReporter().getId().equals(principal.getId());
        if (!isAdmin && !isReporter) {
            throw new AccessDeniedException("Only the reporter or an administrator can cancel this request.");
        }
        if (TERMINAL_STATUSES.contains(emergency.getStatus())) {
            throw new BadRequestException("Emergency is already " + emergency.getStatus());
        }

        EmergencyStatus prev = emergency.getStatus();
        emergency.setStatus(EmergencyStatus.CANCELLED);
        emergencyRepository.save(emergency);

        List<Assignment> activeAssignments = assignmentRepository.findByEmergencyIdOrderByAttemptNumberDesc(id).stream()
                .filter(a -> a.getStatus() == AssignmentStatus.PENDING
                        || a.getStatus() == AssignmentStatus.ACCEPTED
                        || a.getStatus() == AssignmentStatus.IN_PROGRESS)
                .toList();

        User actor = userRepository.findById(principal.getId()).orElse(null);

        for (Assignment a : activeAssignments) {
            a.setStatus(AssignmentStatus.CANCELLED);
            assignmentRepository.save(a);
            notificationService.notifyUser(
                    a.getVolunteerProfile().getUser(),
                    "Assignment Cancelled: " + emergency.getEmergencyCode(),
                    "The emergency request " + emergency.getEmergencyCode() + " was cancelled.",
                    NotificationType.STATUS_CHANGE,
                    "EMERGENCY",
                    emergency.getId(),
                    "/volunteer/dashboard"
            );
        }

        EmergencyLog logEntry = new EmergencyLog();
        logEntry.setEmergency(emergency);
        logEntry.setActorUser(actor);
        logEntry.setEventType("EMERGENCY_CANCELLED");
        logEntry.setPreviousStatus(prev);
        logEntry.setNewStatus(EmergencyStatus.CANCELLED);
        logEntry.setDetails(reason != null && !reason.isBlank() ? reason : "Cancelled by user.");
        emergencyLogRepository.save(logEntry);

        auditService.log(actor, "EMERGENCY_CANCELLED", "EMERGENCY", emergency.getId(),
                "Cancelled " + emergency.getEmergencyCode());

        return buildDetailDto(emergency);
    }

    @Transactional
    public EmergencyDetailDto adminUpdateStatus(Long id, Long adminUserId, UpdateEmergencyStatusRequest req) {
        Emergency emergency = emergencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency not found."));
        User admin = userRepository.findById(adminUserId).orElse(null);

        EmergencyStatus prev = emergency.getStatus();
        emergency.setStatus(req.status());
        if (req.status() == EmergencyStatus.RESOLVED && emergency.getResolvedAt() == null) {
            emergency.setResolvedAt(Instant.now());
        }
        Emergency saved = emergencyRepository.save(emergency);

        EmergencyLog logEntry = new EmergencyLog();
        logEntry.setEmergency(saved);
        logEntry.setActorUser(admin);
        logEntry.setEventType("ADMIN_STATUS_OVERRIDE");
        logEntry.setPreviousStatus(prev);
        logEntry.setNewStatus(req.status());
        logEntry.setDetails(req.reason() != null && !req.reason().isBlank() ? req.reason() : "Updated by administrator.");
        emergencyLogRepository.save(logEntry);

        notificationService.notifyUser(
                saved.getReporter(),
                "Emergency Status Updated: " + saved.getEmergencyCode(),
                "Status changed from " + prev + " to " + req.status() + ".",
                NotificationType.STATUS_CHANGE,
                "EMERGENCY",
                saved.getId(),
                "/emergencies/" + saved.getId()
        );

        auditService.log(admin, "EMERGENCY_STATUS_UPDATED", "EMERGENCY", saved.getId(),
                prev + " -> " + req.status());

        return buildDetailDto(saved);
    }

    @Transactional
    public EmergencyDetailDto triggerManualRematch(Long id, Long adminUserId) {
        Emergency emergency = emergencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency not found."));
        User admin = userRepository.findById(adminUserId).orElse(null);
        matchingService.assignBestVolunteer(emergency, admin, true);
        return buildDetailDto(emergencyRepository.findById(id).orElse(emergency));
    }

    public List<AdminCandidateVolunteerDto> getAdminCandidatesForEmergency(Long id) {
        Emergency emergency = emergencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency not found."));
        return matchingService.listCandidatesForAdmin(emergency);
    }

    @Transactional
    public EmergencyDetailDto adminManualAssign(Long id, Long adminUserId, ManualAssignRequest req) {
        Emergency emergency = emergencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency not found."));
        VolunteerProfile vp = volunteerProfileRepository.findById(req.volunteerProfileId())
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found."));
        User admin = userRepository.findById(adminUserId).orElse(null);

        matchingService.adminManualAssign(emergency, vp, admin, req.reason());
        auditService.log(admin, "ADMIN_MANUAL_ASSIGN", "EMERGENCY", emergency.getId(),
                "Manually assigned volunteer " + vp.getUser().getFullName() + " to " + emergency.getEmergencyCode());
        return buildDetailDto(emergencyRepository.findById(id).orElse(emergency));
    }

    private EmergencyDetailDto buildDetailDto(Emergency emergency) {
        List<Assignment> assignments = assignmentRepository.findByEmergencyIdOrderByAttemptNumberDesc(emergency.getId());
        AssignmentDto active = assignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.PENDING
                        || a.getStatus() == AssignmentStatus.ACCEPTED
                        || a.getStatus() == AssignmentStatus.IN_PROGRESS)
                .findFirst()
                .map(AssignmentDto::from)
                .orElse(null);

        List<AssignmentDto> assignmentDtos = assignments.stream().map(AssignmentDto::from).toList();
        List<AssignmentHistoryDto> historyDtos = assignmentHistoryRepository
                .findByEmergencyIdOrderByCreatedAtAsc(emergency.getId())
                .stream()
                .map(AssignmentHistoryDto::from)
                .toList();
        List<EmergencyLogDto> logDtos = emergencyLogRepository
                .findByEmergencyIdOrderByCreatedAtAsc(emergency.getId())
                .stream()
                .map(EmergencyLogDto::from)
                .toList();

        return new EmergencyDetailDto(
                EmergencyDto.from(emergency),
                active,
                assignmentDtos,
                historyDtos,
                logDtos
        );
    }
}
