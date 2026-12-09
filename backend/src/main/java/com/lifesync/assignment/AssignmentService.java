package com.lifesync.assignment;

import com.lifesync.analytics.AuditService;
import com.lifesync.assignment.AssignmentDtos.AssignmentDto;
import com.lifesync.emergency.*;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ConflictException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.matching.VolunteerMatchingService;
import com.lifesync.notification.NotificationService;
import com.lifesync.notification.NotificationType;
import com.lifesync.user.User;
import com.lifesync.volunteer.VolunteerProfile;
import com.lifesync.volunteer.VolunteerProfileRepository;
import com.lifesync.volunteer.VolunteerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentHistoryRepository historyRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final EmergencyRepository emergencyRepository;
    private final EmergencyLogRepository emergencyLogRepository;
    private final VolunteerMatchingService matchingService;
    private final VolunteerService volunteerService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public AssignmentService(
            AssignmentRepository assignmentRepository,
            AssignmentHistoryRepository historyRepository,
            VolunteerProfileRepository volunteerProfileRepository,
            EmergencyRepository emergencyRepository,
            EmergencyLogRepository emergencyLogRepository,
            VolunteerMatchingService matchingService,
            VolunteerService volunteerService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.assignmentRepository = assignmentRepository;
        this.historyRepository = historyRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.emergencyRepository = emergencyRepository;
        this.emergencyLogRepository = emergencyLogRepository;
        this.matchingService = matchingService;
        this.volunteerService = volunteerService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<AssignmentDto> getMyAssignments(Long volunteerUserId, boolean activeOnly) {
        VolunteerProfile profile = volunteerProfileRepository.findByUserId(volunteerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found."));
        List<Assignment> assignments = activeOnly
                ? assignmentRepository.findByVolunteerProfileIdAndStatusInOrderByAssignedAtDesc(
                        profile.getId(),
                        List.of(AssignmentStatus.PENDING, AssignmentStatus.ACCEPTED, AssignmentStatus.IN_PROGRESS))
                : assignmentRepository.findByVolunteerProfileIdOrderByAssignedAtDesc(profile.getId());
        return assignments.stream().map(AssignmentDto::from).toList();
    }

    public Page<AssignmentDto> getAllAssignments(Pageable pageable) {
        return assignmentRepository.findAllByOrderByAssignedAtDesc(pageable).map(AssignmentDto::from);
    }

    @Transactional
    public AssignmentDto acceptAssignment(Long assignmentId, Long volunteerUserId) {
        Assignment assignment = assignmentRepository.findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found."));

        verifyOwnership(assignment, volunteerUserId);
        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new ConflictException("Assignment is no longer pending (current status: " + assignment.getStatus() + ").");
        }
        if (assignment.getExpiresAt().isBefore(Instant.now())) {
            throw new ConflictException("Assignment window has already expired and is being reassigned.");
        }

        Instant now = Instant.now();
        assignment.setStatus(AssignmentStatus.ACCEPTED);
        assignment.setRespondedAt(now);
        Assignment saved = assignmentRepository.save(assignment);

        VolunteerProfile vp = saved.getVolunteerProfile();
        vp.setTotalAccepted(vp.getTotalAccepted() + 1);
        volunteerService.recalculateReliability(vp);

        Emergency emergency = saved.getEmergency();
        EmergencyStatus prev = emergency.getStatus();
        emergency.setStatus(EmergencyStatus.ACCEPTED);
        emergency.setAcceptedAt(now);
        emergencyRepository.save(emergency);

        recordHistory(saved, "ACCEPTED", "Volunteer accepted the assignment.");
        recordEmergencyLog(emergency, vp.getUser(), "ASSIGNMENT_ACCEPTED", prev, EmergencyStatus.ACCEPTED,
                vp.getUser().getFullName() + " accepted emergency assignment #" + saved.getAttemptNumber());

        notificationService.notifyUser(
                emergency.getReporter(),
                "Volunteer Accepted Request",
                vp.getUser().getFullName() + " accepted your request (" + emergency.getEmergencyCode() + ") and is preparing to assist.",
                NotificationType.ASSIGNMENT_ACCEPTED,
                "EMERGENCY",
                emergency.getId(),
                "/emergencies/" + emergency.getId()
        );

        auditService.log(vp.getUser(), "ASSIGNMENT_ACCEPTED", "ASSIGNMENT", saved.getId(),
                "Accepted emergency " + emergency.getEmergencyCode());

        return AssignmentDto.from(saved);
    }

    @Transactional
    public AssignmentDto rejectAssignment(Long assignmentId, Long volunteerUserId, String reason) {
        Assignment assignment = assignmentRepository.findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found."));

        verifyOwnership(assignment, volunteerUserId);
        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new ConflictException("Assignment cannot be rejected in state: " + assignment.getStatus());
        }

        Instant now = Instant.now();
        assignment.setStatus(AssignmentStatus.REJECTED);
        assignment.setRespondedAt(now);
        assignment.setRejectionReason(reason != null && !reason.isBlank() ? reason.trim() : "Volunteer declined assignment");
        Assignment saved = assignmentRepository.save(assignment);

        VolunteerProfile vp = saved.getVolunteerProfile();
        vp.setTotalRejected(vp.getTotalRejected() + 1);
        volunteerService.recalculateReliability(vp);

        Emergency emergency = saved.getEmergency();
        recordHistory(saved, "REJECTED", saved.getRejectionReason());
        recordEmergencyLog(emergency, vp.getUser(), "ASSIGNMENT_REJECTED", emergency.getStatus(), emergency.getStatus(),
                vp.getUser().getFullName() + " rejected assignment #" + saved.getAttemptNumber() + ": " + saved.getRejectionReason());

        notificationService.notifyUser(
                emergency.getReporter(),
                "Automatic Volunteer Reassignment Initiated",
                "The initial volunteer could not accept " + emergency.getEmergencyCode() + ". Rescue Bridge is matching the next best volunteer.",
                NotificationType.REASSIGNMENT,
                "EMERGENCY",
                emergency.getId(),
                "/emergencies/" + emergency.getId()
        );

        auditService.log(vp.getUser(), "ASSIGNMENT_REJECTED", "ASSIGNMENT", saved.getId(),
                "Rejected emergency " + emergency.getEmergencyCode());

        matchingService.assignBestVolunteer(emergency, vp.getUser(), true);
        return AssignmentDto.from(saved);
    }

    @Transactional
    public AssignmentDto updateStatus(Long assignmentId, Long volunteerUserId, AssignmentStatus nextStatus, String notes) {
        Assignment assignment = assignmentRepository.findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found."));
        verifyOwnership(assignment, volunteerUserId);

        if (nextStatus != AssignmentStatus.IN_PROGRESS && nextStatus != AssignmentStatus.COMPLETED) {
            throw new BadRequestException("Allowed status transitions: IN_PROGRESS or COMPLETED.");
        }
        if (assignment.getStatus() != AssignmentStatus.ACCEPTED && assignment.getStatus() != AssignmentStatus.IN_PROGRESS) {
            throw new ConflictException("Assignment must be ACCEPTED or IN_PROGRESS before updating to " + nextStatus);
        }

        Instant now = Instant.now();
        assignment.setStatus(nextStatus);
        if (nextStatus == AssignmentStatus.COMPLETED) {
            assignment.setCompletedAt(now);
        }
        Assignment saved = assignmentRepository.save(assignment);

        VolunteerProfile vp = saved.getVolunteerProfile();
        Emergency emergency = saved.getEmergency();
        EmergencyStatus prevEmgStatus = emergency.getStatus();

        if (nextStatus == AssignmentStatus.IN_PROGRESS) {
            emergency.setStatus(EmergencyStatus.IN_PROGRESS);
            emergencyRepository.save(emergency);
            recordHistory(saved, "IN_PROGRESS", notes != null ? notes : "Volunteer is en route / assisting.");
            recordEmergencyLog(emergency, vp.getUser(), "ASSISTANCE_IN_PROGRESS", prevEmgStatus, EmergencyStatus.IN_PROGRESS,
                    vp.getUser().getFullName() + " marked assistance as IN_PROGRESS.");
            notificationService.notifyUser(
                    emergency.getReporter(),
                    "Volunteer En Route / Assisting",
                    vp.getUser().getFullName() + " is now actively assisting on " + emergency.getEmergencyCode() + ".",
                    NotificationType.STATUS_CHANGE,
                    "EMERGENCY",
                    emergency.getId(),
                    "/emergencies/" + emergency.getId()
            );
        } else {
            emergency.setStatus(EmergencyStatus.RESOLVED);
            emergency.setResolvedAt(now);
            emergencyRepository.save(emergency);

            vp.setTotalCompleted(vp.getTotalCompleted() + 1);
            volunteerService.recalculateReliability(vp);

            recordHistory(saved, "COMPLETED", notes != null ? notes : "Assistance completed and emergency resolved.");
            recordEmergencyLog(emergency, vp.getUser(), "EMERGENCY_RESOLVED", prevEmgStatus, EmergencyStatus.RESOLVED,
                    vp.getUser().getFullName() + " completed the task and marked emergency RESOLVED.");
            notificationService.notifyUser(
                    emergency.getReporter(),
                    "Emergency Request Resolved",
                    emergency.getEmergencyCode() + " has been marked resolved. Please share feedback on the assistance received.",
                    NotificationType.RESOLVED,
                    "EMERGENCY",
                    emergency.getId(),
                    "/emergencies/" + emergency.getId()
            );
        }

        auditService.log(vp.getUser(), "ASSIGNMENT_" + nextStatus.name(), "ASSIGNMENT", saved.getId(),
                "Updated assignment for " + emergency.getEmergencyCode());

        return AssignmentDto.from(saved);
    }

    @Transactional
    public void handleTimedOutAssignment(Long assignmentId) {
        Assignment assignment = assignmentRepository.findByIdForUpdate(assignmentId).orElse(null);
        if (assignment == null || assignment.getStatus() != AssignmentStatus.PENDING) {
            return;
        }
        if (assignment.getExpiresAt().isAfter(Instant.now())) {
            return;
        }

        assignment.setStatus(AssignmentStatus.TIMED_OUT);
        assignment.setRespondedAt(Instant.now());
        assignment.setRejectionReason("No response within configured timeout window");
        assignmentRepository.save(assignment);

        VolunteerProfile vp = assignment.getVolunteerProfile();
        vp.setTotalTimedOut(vp.getTotalTimedOut() + 1);
        volunteerService.recalculateReliability(vp);

        Emergency emergency = assignment.getEmergency();
        recordHistory(assignment, "TIMED_OUT", "Volunteer did not respond before expiration.");
        recordEmergencyLog(emergency, null, "ASSIGNMENT_TIMED_OUT", emergency.getStatus(), emergency.getStatus(),
                "Assignment #" + assignment.getAttemptNumber() + " to " + vp.getUser().getFullName()
                        + " timed out. Triggering automatic reassignment.");

        notificationService.notifyUser(
                vp.getUser(),
                "Assignment Request Expired",
                "Your assignment window for " + emergency.getEmergencyCode() + " timed out and was reassigned.",
                NotificationType.REASSIGNMENT,
                "EMERGENCY",
                emergency.getId(),
                "/volunteer/dashboard"
        );

        notificationService.notifyUser(
                emergency.getReporter(),
                "Automatic Reassignment Triggered",
                "Previous volunteer did not respond in time for " + emergency.getEmergencyCode() + ". Searching for next available volunteer.",
                NotificationType.REASSIGNMENT,
                "EMERGENCY",
                emergency.getId(),
                "/emergencies/" + emergency.getId()
        );

        matchingService.assignBestVolunteer(emergency, null, true);
    }

    private void verifyOwnership(Assignment assignment, Long volunteerUserId) {
        if (!assignment.getVolunteerProfile().getUser().getId().equals(volunteerUserId)) {
            throw new BadRequestException("You are not authorized to act on this assignment.");
        }
    }

    private void recordHistory(Assignment assignment, String action, String reason) {
        AssignmentHistory history = new AssignmentHistory();
        history.setAssignment(assignment);
        history.setEmergency(assignment.getEmergency());
        history.setVolunteerProfile(assignment.getVolunteerProfile());
        history.setAttemptNumber(assignment.getAttemptNumber());
        history.setAction(action);
        history.setScore(assignment.getMatchScore());
        history.setReason(reason);
        historyRepository.save(history);
    }

    private void recordEmergencyLog(
            Emergency emergency, User actor, String eventType, EmergencyStatus prev, EmergencyStatus next, String details
    ) {
        EmergencyLog log = new EmergencyLog();
        log.setEmergency(emergency);
        log.setActorUser(actor);
        log.setEventType(eventType);
        log.setPreviousStatus(prev);
        log.setNewStatus(next);
        log.setDetails(details);
        emergencyLogRepository.save(log);
    }
}
