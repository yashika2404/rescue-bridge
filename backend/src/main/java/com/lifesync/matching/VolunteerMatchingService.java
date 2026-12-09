package com.lifesync.matching;

import com.lifesync.assignment.*;
import com.lifesync.common.GeoUtils;
import com.lifesync.config.AppProperties;
import com.lifesync.emergency.*;
import com.lifesync.notification.NotificationService;
import com.lifesync.notification.NotificationType;
import com.lifesync.user.AccountStatus;
import com.lifesync.user.User;
import com.lifesync.volunteer.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class VolunteerMatchingService {

    private static final Logger log = LoggerFactory.getLogger(VolunteerMatchingService.class);
    private static final List<AssignmentStatus> ACTIVE_ASSIGNMENT_STATUSES =
            List.of(AssignmentStatus.PENDING, AssignmentStatus.ACCEPTED, AssignmentStatus.IN_PROGRESS);

    private final VolunteerProfileRepository volunteerProfileRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentHistoryRepository assignmentHistoryRepository;
    private final EmergencyRepository emergencyRepository;
    private final EmergencyLogRepository emergencyLogRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final AppProperties appProperties;

    public VolunteerMatchingService(
            VolunteerProfileRepository volunteerProfileRepository,
            AssignmentRepository assignmentRepository,
            AssignmentHistoryRepository assignmentHistoryRepository,
            EmergencyRepository emergencyRepository,
            EmergencyLogRepository emergencyLogRepository,
            NotificationService notificationService,
            SimpMessagingTemplate messagingTemplate,
            AppProperties appProperties
    ) {
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentHistoryRepository = assignmentHistoryRepository;
        this.emergencyRepository = emergencyRepository;
        this.emergencyLogRepository = emergencyLogRepository;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
        this.appProperties = appProperties;
    }

    /**
     * 10-step weighted matching algorithm (default 40% skill, 30% proximity, 20% availability, 10% reliability).
     */
    public List<ScoredCandidate> rankEligibleVolunteers(Emergency emergency, Set<Long> excludedVolunteerIds) {
        Set<String> requiredSkillCodes = emergency.getCategory().getRequiredSkills().stream()
                .map(VolunteerSkill::getCode)
                .collect(Collectors.toSet());

        List<VolunteerProfile> verifiedCandidates = volunteerProfileRepository
                .findEligibleCandidates(VerificationStatus.VERIFIED, AccountStatus.ACTIVE);

        AppProperties.Matching matchingCfg = appProperties.getMatching();
        AppProperties.Matching.Weights weights = matchingCfg.getWeights();
        int maxWorkload = matchingCfg.getMaxActiveAssignments();

        List<ScoredCandidate> ranked = new ArrayList<>();

        for (VolunteerProfile vp : verifiedCandidates) {
            if (excludedVolunteerIds.contains(vp.getId())) {
                continue;
            }
            if (vp.getUser().getId().equals(emergency.getReporter().getId())) {
                continue;
            }

            VolunteerAvailability avail = vp.getAvailability();
            if (avail == null || !avail.isAvailable()
                    || avail.getStatus() == AvailabilityStatus.OFFLINE
                    || avail.getStatus() == AvailabilityStatus.BUSY) {
                continue;
            }

            Double volLat = avail.getCurrentLatitude() != null ? avail.getCurrentLatitude() : vp.getUser().getLatitude();
            Double volLng = avail.getCurrentLongitude() != null ? avail.getCurrentLongitude() : vp.getUser().getLongitude();
            if (volLat == null || volLng == null) {
                continue;
            }

            double distanceKm = GeoUtils.distanceKm(emergency.getLatitude(), emergency.getLongitude(), volLat, volLng);
            if (distanceKm > vp.getServiceRadiusKm()) {
                continue;
            }

            int activeCount = (int) assignmentRepository.countByVolunteerProfileIdAndStatusIn(
                    vp.getId(), ACTIVE_ASSIGNMENT_STATUSES);
            if (activeCount >= maxWorkload) {
                continue;
            }

            // 1. Skill compatibility (0..100)
            Set<String> volSkillCodes = vp.getSkills().stream()
                    .map(VolunteerSkill::getCode)
                    .collect(Collectors.toSet());
            List<String> matchedSkills = requiredSkillCodes.stream()
                    .filter(volSkillCodes::contains)
                    .sorted()
                    .toList();

            double skillScore;
            if (requiredSkillCodes.isEmpty()) {
                skillScore = 80.0;
            } else {
                double ratio = (double) matchedSkills.size() / requiredSkillCodes.size();
                double breadthBonus = Math.min(10.0, Math.max(0, volSkillCodes.size() - matchedSkills.size()) * 2.5);
                skillScore = Math.min(100.0, (ratio * 90.0) + (matchedSkills.isEmpty() ? 0.0 : breadthBonus + 10.0 * ratio));
                skillScore = Math.min(100.0, Math.round(skillScore * 100.0) / 100.0);
            }

            // 2. Geographical proximity (0..100)
            double radius = Math.max(1.0, vp.getServiceRadiusKm());
            double proximityScore = Math.max(0.0, Math.min(100.0, (1.0 - (distanceKm / radius)) * 100.0));
            proximityScore = Math.round(proximityScore * 100.0) / 100.0;

            // 3. Availability & workload (0..100)
            double baseAvailability = avail.getStatus() == AvailabilityStatus.AVAILABLE_NOW ? 100.0 : 75.0;
            double availabilityScore = Math.max(10.0, baseAvailability - (activeCount * 20.0));

            // 4. Reliability (0..100)
            double reliabilityScore = Math.max(0.0, Math.min(100.0, vp.getReliabilityScore()));

            double totalScore = (weights.getSkill() * skillScore)
                    + (weights.getProximity() * proximityScore)
                    + (weights.getAvailability() * availabilityScore)
                    + (weights.getReliability() * reliabilityScore);
            totalScore = Math.round(totalScore * 100.0) / 100.0;

            String explanation = String.format(
                    "Match %.1f/100 (Skill %.0f%% [%.0f], Proximity %.0f%% [%.2f km / %.0f km radius], Availability %.0f%% [%s, %d active], Reliability %.0f%% [%.1f]). Matched skills: %s.",
                    totalScore,
                    weights.getSkill() * 100, skillScore,
                    weights.getProximity() * 100, distanceKm, vp.getServiceRadiusKm(),
                    weights.getAvailability() * 100, avail.getStatus(), activeCount,
                    weights.getReliability() * 100, reliabilityScore,
                    matchedSkills.isEmpty() ? "General support" : String.join(", ", matchedSkills)
            );

            ranked.add(new ScoredCandidate(
                    vp,
                    totalScore,
                    skillScore,
                    proximityScore,
                    availabilityScore,
                    reliabilityScore,
                    distanceKm,
                    activeCount,
                    matchedSkills,
                    explanation
            ));
        }

        ranked.sort(Comparator
                .comparingDouble(ScoredCandidate::matchScore).reversed()
                .thenComparingDouble(ScoredCandidate::distanceKm)
                .thenComparingInt(ScoredCandidate::activeAssignments));

        return ranked;
    }

    @Transactional
    public Optional<Assignment> assignBestVolunteer(Emergency emergency, User actor, boolean isReassignment) {
        if (emergency.getStatus() == EmergencyStatus.RESOLVED || emergency.getStatus() == EmergencyStatus.CANCELLED) {
            return Optional.empty();
        }

        Optional<Assignment> existingActive = assignmentRepository.findFirstByEmergencyIdAndStatusInOrderByAttemptNumberDesc(
                emergency.getId(), ACTIVE_ASSIGNMENT_STATUSES);
        if (existingActive.isPresent()) {
            log.debug("Emergency {} already has an active assignment {}", emergency.getEmergencyCode(), existingActive.get().getId());
            return existingActive;
        }

        List<Long> previouslyAttempted = assignmentRepository.findAttemptedVolunteerIdsByEmergencyId(emergency.getId());
        Set<Long> excludedIds = new HashSet<>(previouslyAttempted);

        EmergencyStatus prevStatus = emergency.getStatus();
        emergency.setStatus(EmergencyStatus.MATCHING_VOLUNTEERS);
        emergencyRepository.save(emergency);

        List<ScoredCandidate> ranked = rankEligibleVolunteers(emergency, excludedIds);
        if (ranked.isEmpty()) {
            emergency.setStatus(EmergencyStatus.UNDER_REVIEW);
            emergencyRepository.save(emergency);

            recordEmergencyLog(
                    emergency,
                    actor,
                    isReassignment ? "REASSIGNMENT_POOL_EXHAUSTED" : "NO_ELIGIBLE_VOLUNTEER",
                    prevStatus,
                    EmergencyStatus.UNDER_REVIEW,
                    "No verified available volunteers found within service radius (excluded " + excludedIds.size() + " prior attempts). Escalated for administrator review."
            );

            notificationService.notifyUser(
                    emergency.getReporter(),
                    "Request Under Coordinator Review",
                    "No nearby verified volunteers are currently available for " + emergency.getEmergencyCode()
                            + ". Administrators have been alerted. If life-threatening, contact official emergency services (112/911).",
                    NotificationType.STATUS_CHANGE,
                    "EMERGENCY",
                    emergency.getId(),
                    "/emergencies/" + emergency.getId()
            );

            notificationService.notifyAdmins(
                    "Unmatched Emergency Escalation",
                    "Emergency " + emergency.getEmergencyCode() + " (" + emergency.getCategory().getName() + ") has no available volunteers nearby.",
                    NotificationType.STATUS_CHANGE,
                    "EMERGENCY",
                    emergency.getId(),
                    "/emergencies/" + emergency.getId()
            );

            broadcastEmergencyUpdate(emergency);
            return Optional.empty();
        }

        ScoredCandidate top = ranked.get(0);
        int attemptNumber = previouslyAttempted.size() + 1;
        Assignment savedAssignment = createAndDispatchAssignment(
                emergency,
                top,
                actor,
                attemptNumber,
                isReassignment ? "REASSIGNED" : "ASSIGNED",
                isReassignment ? "VOLUNTEER_REASSIGNED" : "VOLUNTEER_ASSIGNED",
                isReassignment
        );
        return Optional.of(savedAssignment);
    }

    /**
     * Lists all verified, active volunteers with distance and radius diagnostics for admin manual dispatch.
     */
    public List<EmergencyDtos.AdminCandidateVolunteerDto> listCandidatesForAdmin(Emergency emergency) {
        List<VolunteerProfile> verified = volunteerProfileRepository
                .findEligibleCandidates(VerificationStatus.VERIFIED, AccountStatus.ACTIVE);
        Set<Long> attemptedIds = new HashSet<>(
                assignmentRepository.findAttemptedVolunteerIdsByEmergencyId(emergency.getId()));

        List<EmergencyDtos.AdminCandidateVolunteerDto> result = new ArrayList<>();
        for (VolunteerProfile vp : verified) {
            if (vp.getUser().getId().equals(emergency.getReporter().getId())) {
                continue;
            }
            VolunteerAvailability avail = vp.getAvailability();
            Double volLat = (avail != null && avail.getCurrentLatitude() != null)
                    ? avail.getCurrentLatitude() : vp.getUser().getLatitude();
            Double volLng = (avail != null && avail.getCurrentLongitude() != null)
                    ? avail.getCurrentLongitude() : vp.getUser().getLongitude();
            double distanceKm = (volLat != null && volLng != null)
                    ? GeoUtils.distanceKm(emergency.getLatitude(), emergency.getLongitude(), volLat, volLng)
                    : 9999.0;
            boolean withinRadius = distanceKm <= vp.getServiceRadiusKm();
            int activeCount = (int) assignmentRepository.countByVolunteerProfileIdAndStatusIn(
                    vp.getId(), ACTIVE_ASSIGNMENT_STATUSES);

            result.add(new EmergencyDtos.AdminCandidateVolunteerDto(
                    vp.getId(),
                    vp.getUser().getFullName(),
                    vp.getUser().getEmail(),
                    vp.getUser().getPhone(),
                    vp.getUser().getCity(),
                    avail != null ? avail.getStatus().name() : AvailabilityStatus.OFFLINE.name(),
                    avail != null && avail.isAvailable(),
                    vp.getServiceRadiusKm(),
                    distanceKm,
                    withinRadius,
                    activeCount,
                    vp.getReliabilityScore(),
                    vp.getSkills().stream().map(VolunteerSkill::getName).sorted().toList(),
                    attemptedIds.contains(vp.getId())
            ));
        }

        result.sort(Comparator
                .comparing(EmergencyDtos.AdminCandidateVolunteerDto::withinRadius).reversed()
                .thenComparingDouble(EmergencyDtos.AdminCandidateVolunteerDto::distanceKm));
        return result;
    }

    /**
     * Allows an administrator to manually dispatch a verified volunteer (including out-of-radius override).
     */
    @Transactional
    public Assignment adminManualAssign(Emergency emergency, VolunteerProfile vp, User admin, String reason) {
        if (emergency.getStatus() == EmergencyStatus.RESOLVED || emergency.getStatus() == EmergencyStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot assign a volunteer to a " + emergency.getStatus() + " emergency.");
        }

        Optional<Assignment> existingActive = assignmentRepository.findFirstByEmergencyIdAndStatusInOrderByAttemptNumberDesc(
                emergency.getId(), ACTIVE_ASSIGNMENT_STATUSES);
        if (existingActive.isPresent()) {
            Assignment active = existingActive.get();
            if (active.getStatus() == AssignmentStatus.ACCEPTED || active.getStatus() == AssignmentStatus.IN_PROGRESS) {
                throw new IllegalArgumentException("An active volunteer has already accepted this emergency.");
            }
            active.setStatus(AssignmentStatus.CANCELLED);
            active.setRejectionReason("Superseded by administrator manual assignment");
            assignmentRepository.save(active);
        }

        VolunteerAvailability avail = vp.getAvailability();
        Double volLat = (avail != null && avail.getCurrentLatitude() != null)
                ? avail.getCurrentLatitude() : vp.getUser().getLatitude();
        Double volLng = (avail != null && avail.getCurrentLongitude() != null)
                ? avail.getCurrentLongitude() : vp.getUser().getLongitude();
        double distanceKm = (volLat != null && volLng != null)
                ? GeoUtils.distanceKm(emergency.getLatitude(), emergency.getLongitude(), volLat, volLng)
                : 0.0;

        Set<String> requiredSkillCodes = emergency.getCategory().getRequiredSkills().stream()
                .map(VolunteerSkill::getCode)
                .collect(Collectors.toSet());
        Set<String> volSkillCodes = vp.getSkills().stream()
                .map(VolunteerSkill::getCode)
                .collect(Collectors.toSet());
        List<String> matchedSkills = requiredSkillCodes.stream()
                .filter(volSkillCodes::contains)
                .sorted()
                .toList();

        double skillScore = requiredSkillCodes.isEmpty() ? 80.0
                : Math.min(100.0, Math.round(((double) matchedSkills.size() / requiredSkillCodes.size()) * 10000.0) / 100.0);
        double proximityScore = Math.max(0.0, Math.min(100.0,
                Math.round((1.0 - (distanceKm / Math.max(1.0, vp.getServiceRadiusKm()))) * 10000.0) / 100.0));
        double availabilityScore = (avail != null && avail.isAvailable()) ? 90.0 : 50.0;
        double reliabilityScore = Math.max(0.0, Math.min(100.0, vp.getReliabilityScore()));

        AppProperties.Matching.Weights weights = appProperties.getMatching().getWeights();
        double totalScore = Math.round(((weights.getSkill() * skillScore)
                + (weights.getProximity() * proximityScore)
                + (weights.getAvailability() * availabilityScore)
                + (weights.getReliability() * reliabilityScore)) * 100.0) / 100.0;

        String note = (reason != null && !reason.isBlank()) ? reason.trim() : "Administrator manual dispatch override";
        String explanation = String.format(
                "Manual Admin Dispatch (%s): %.2f km away (configured radius %.0f km). Match %.1f/100.",
                note, distanceKm, vp.getServiceRadiusKm(), totalScore
        );

        int activeCount = (int) assignmentRepository.countByVolunteerProfileIdAndStatusIn(
                vp.getId(), ACTIVE_ASSIGNMENT_STATUSES);
        ScoredCandidate candidate = new ScoredCandidate(
                vp, totalScore, skillScore, proximityScore, availabilityScore, reliabilityScore,
                distanceKm, activeCount, matchedSkills, explanation
        );

        int attemptNumber = assignmentRepository.findAttemptedVolunteerIdsByEmergencyId(emergency.getId()).size() + 1;
        return createAndDispatchAssignment(
                emergency, candidate, admin, attemptNumber, "ADMIN_ASSIGNED", "ADMIN_MANUAL_ASSIGNMENT", false);
    }

    private Assignment createAndDispatchAssignment(
            Emergency emergency,
            ScoredCandidate top,
            User actor,
            int attemptNumber,
            String historyAction,
            String logEventType,
            boolean isReassignment
    ) {
        EmergencyStatus prevStatus = emergency.getStatus();
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(appProperties.getMatching().getAssignmentTimeoutSeconds());

        Assignment assignment = new Assignment();
        assignment.setEmergency(emergency);
        assignment.setVolunteerProfile(top.volunteerProfile());
        assignment.setStatus(AssignmentStatus.PENDING);
        assignment.setAttemptNumber(attemptNumber);
        assignment.setMatchScore(top.matchScore());
        assignment.setSkillScore(top.skillScore());
        assignment.setProximityScore(top.proximityScore());
        assignment.setAvailabilityScore(top.availabilityScore());
        assignment.setReliabilityScore(top.reliabilityScore());
        assignment.setDistanceKm(top.distanceKm());
        assignment.setMatchExplanation(top.explanation());
        assignment.setAssignedAt(now);
        assignment.setExpiresAt(expiresAt);

        Assignment savedAssignment = assignmentRepository.save(assignment);

        VolunteerProfile vp = top.volunteerProfile();
        vp.setTotalAssigned(vp.getTotalAssigned() + 1);
        volunteerProfileRepository.save(vp);

        AssignmentHistory history = new AssignmentHistory();
        history.setAssignment(savedAssignment);
        history.setEmergency(emergency);
        history.setVolunteerProfile(vp);
        history.setAttemptNumber(attemptNumber);
        history.setAction(historyAction);
        history.setScore(top.matchScore());
        history.setReason(top.explanation());
        assignmentHistoryRepository.save(history);

        emergency.setStatus(EmergencyStatus.VOLUNTEER_ASSIGNED);
        if (emergency.getAssignedAt() == null) {
            emergency.setAssignedAt(now);
        }
        emergencyRepository.save(emergency);

        recordEmergencyLog(
                emergency,
                actor,
                logEventType,
                prevStatus,
                EmergencyStatus.VOLUNTEER_ASSIGNED,
                "Attempt #" + attemptNumber + ": Assigned to " + vp.getUser().getFullName() + " — " + top.explanation()
        );

        notificationService.notifyUser(
                vp.getUser(),
                (isReassignment ? "Reassigned Emergency Request: " : "New Emergency Assignment: ") + emergency.getEmergencyCode(),
                emergency.getTitle() + " (" + top.distanceKm() + " km away). Respond before timeout.",
                isReassignment ? NotificationType.REASSIGNMENT : NotificationType.ASSIGNMENT_REQUEST,
                "EMERGENCY",
                emergency.getId(),
                "/volunteer/dashboard"
        );

        notificationService.notifyUser(
                emergency.getReporter(),
                isReassignment ? "New Volunteer Assigned" : "Volunteer Assigned",
                "Volunteer " + vp.getUser().getFullName() + " (" + top.distanceKm() + " km away) has been assigned to "
                        + emergency.getEmergencyCode() + " and notified.",
                isReassignment ? NotificationType.REASSIGNMENT : NotificationType.STATUS_CHANGE,
                "EMERGENCY",
                emergency.getId(),
                "/emergencies/" + emergency.getId()
        );

        broadcastEmergencyUpdate(emergency);
        return savedAssignment;
    }

    private void recordEmergencyLog(
            Emergency emergency,
            User actor,
            String eventType,
            EmergencyStatus prev,
            EmergencyStatus next,
            String details
    ) {
        EmergencyLog logEntry = new EmergencyLog();
        logEntry.setEmergency(emergency);
        logEntry.setActorUser(actor);
        logEntry.setEventType(eventType);
        logEntry.setPreviousStatus(prev);
        logEntry.setNewStatus(next);
        logEntry.setDetails(details);
        emergencyLogRepository.save(logEntry);
    }

    private void broadcastEmergencyUpdate(Emergency emergency) {
        try {
            messagingTemplate.convertAndSend("/topic/emergencies", Map.of(
                    "emergencyId", emergency.getId(),
                    "emergencyCode", emergency.getEmergencyCode(),
                    "status", emergency.getStatus().name()
            ));
        } catch (Exception ex) {
            log.debug("WebSocket emergency broadcast skipped: {}", ex.getMessage());
        }
    }
}
