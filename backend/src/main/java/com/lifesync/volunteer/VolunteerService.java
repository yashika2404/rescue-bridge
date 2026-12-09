package com.lifesync.volunteer;

import com.lifesync.analytics.AuditService;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.notification.NotificationService;
import com.lifesync.notification.NotificationType;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.VolunteerDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class VolunteerService {

    private final VolunteerProfileRepository volunteerProfileRepository;
    private final VolunteerAvailabilityRepository availabilityRepository;
    private final VolunteerSkillRepository skillRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public VolunteerService(
            VolunteerProfileRepository volunteerProfileRepository,
            VolunteerAvailabilityRepository availabilityRepository,
            VolunteerSkillRepository skillRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.availabilityRepository = availabilityRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<SkillDto> getAllSkills() {
        return skillRepository.findAll().stream().map(SkillDto::from).toList();
    }

    public VolunteerProfileDto getMyProfile(Long userId) {
        VolunteerProfile profile = volunteerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found for this account."));
        return VolunteerProfileDto.from(profile);
    }

    @Transactional
    public VolunteerProfileDto updateMyProfile(Long userId, UpdateVolunteerProfileRequest req) {
        VolunteerProfile profile = volunteerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found."));

        profile.setServiceRadiusKm(req.serviceRadiusKm());
        profile.setCertificationSummary(req.certificationSummary());
        profile.setGovernmentIdRef(req.governmentIdRef());
        profile.setVehicleType(req.vehicleType());
        profile.setVehiclePlate(req.vehiclePlate());

        if (req.skillCodes() != null && !req.skillCodes().isEmpty()) {
            List<VolunteerSkill> foundSkills = skillRepository.findByCodeIn(req.skillCodes());
            if (foundSkills.isEmpty()) {
                throw new BadRequestException("No valid skill codes provided.");
            }
            profile.setSkills(new HashSet<>(foundSkills));
        }

        VolunteerProfile saved = volunteerProfileRepository.save(profile);
        auditService.log(saved.getUser(), "VOLUNTEER_PROFILE_UPDATED", "VOLUNTEER", saved.getId(),
                "Updated skills, certifications, and service radius (" + req.serviceRadiusKm() + " km)");
        return VolunteerProfileDto.from(saved);
    }

    @Transactional
    public VolunteerProfileDto updateAvailability(Long userId, UpdateAvailabilityRequest req) {
        VolunteerProfile profile = volunteerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found."));

        VolunteerAvailability availability = availabilityRepository.findByVolunteerProfileId(profile.getId())
                .orElseGet(() -> {
                    VolunteerAvailability created = new VolunteerAvailability();
                    created.setVolunteerProfile(profile);
                    return created;
                });

        availability.setAvailable(Boolean.TRUE.equals(req.available()) && req.status() != AvailabilityStatus.OFFLINE);
        availability.setStatus(req.status());
        if (req.currentLatitude() != null) {
            availability.setCurrentLatitude(req.currentLatitude());
            profile.getUser().setLatitude(req.currentLatitude());
        }
        if (req.currentLongitude() != null) {
            availability.setCurrentLongitude(req.currentLongitude());
            profile.getUser().setLongitude(req.currentLongitude());
        }
        if (req.locationLabel() != null) {
            availability.setLocationLabel(req.locationLabel());
        }
        availability.setPreferredShiftStart(req.preferredShiftStart());
        availability.setPreferredShiftEnd(req.preferredShiftEnd());
        availability.setNotes(req.notes());

        availabilityRepository.save(availability);
        userRepository.save(profile.getUser());
        profile.setAvailability(availability);

        auditService.log(profile.getUser(), "VOLUNTEER_AVAILABILITY_UPDATED", "VOLUNTEER", profile.getId(),
                "Availability set to " + req.status() + " (available=" + availability.isAvailable() + ")");
        return VolunteerProfileDto.from(profile);
    }

    public Page<VolunteerProfileDto> listVolunteers(VerificationStatus status, Pageable pageable) {
        if (status != null) {
            return volunteerProfileRepository.findByVerificationStatus(status, pageable).map(VolunteerProfileDto::from);
        }
        return volunteerProfileRepository.findAll(pageable).map(VolunteerProfileDto::from);
    }

    @Transactional
    public VolunteerProfileDto verifyVolunteer(Long volunteerProfileId, Long adminUserId, VerifyVolunteerRequest req) {
        VolunteerProfile profile = volunteerProfileRepository.findById(volunteerProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found."));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found."));

        profile.setVerificationStatus(req.status());
        profile.setVerificationNotes(req.notes());
        profile.setVerifiedByUserId(adminUserId);
        profile.setVerifiedAt(Instant.now());

        VolunteerProfile saved = volunteerProfileRepository.save(profile);

        String title = req.status() == VerificationStatus.VERIFIED
                ? "Volunteer Profile Verified"
                : "Volunteer Verification Update";
        String msg = req.status() == VerificationStatus.VERIFIED
                ? "Your Rescue Bridge volunteer profile has been verified! You can now receive nearby emergency assignments."
                : "Your volunteer verification status was updated to " + req.status()
                  + (req.notes() != null ? ": " + req.notes() : ".");

        notificationService.notifyUser(
                saved.getUser(),
                title,
                msg,
                NotificationType.VOLUNTEER_VERIFICATION,
                "VOLUNTEER",
                saved.getId(),
                "/volunteer/dashboard"
        );

        auditService.log(admin, "VOLUNTEER_VERIFICATION_" + req.status(), "VOLUNTEER", saved.getId(),
                "Admin set verification status to " + req.status());

        return VolunteerProfileDto.from(saved);
    }

    @Transactional
    public void recalculateReliability(VolunteerProfile profile) {
        int assigned = Math.max(1, profile.getTotalAssigned());
        double acceptRatio = (double) profile.getTotalAccepted() / assigned;
        double completeRatio = profile.getTotalAccepted() > 0
                ? (double) profile.getTotalCompleted() / profile.getTotalAccepted()
                : 0.75;
        double ratingFactor = profile.getRatingCount() > 0
                ? profile.getAverageRating() / 5.0
                : 0.75;
        double timeoutPenalty = Math.min(25.0, profile.getTotalTimedOut() * 5.0);

        double score = (acceptRatio * 40.0) + (completeRatio * 40.0) + (ratingFactor * 20.0) - timeoutPenalty;
        profile.setReliabilityScore(Math.max(10.0, Math.min(100.0, Math.round(score * 10.0) / 10.0)));
        volunteerProfileRepository.save(profile);
    }
}
