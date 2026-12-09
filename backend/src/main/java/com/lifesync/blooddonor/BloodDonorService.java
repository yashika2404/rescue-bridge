package com.lifesync.blooddonor;

import com.lifesync.analytics.AuditService;
import com.lifesync.blooddonor.BloodDonorDtos.*;
import com.lifesync.common.GeoUtils;
import com.lifesync.config.AppProperties;
import com.lifesync.emergency.EmergencySeverity;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.notification.NotificationService;
import com.lifesync.notification.NotificationType;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BloodDonorService {

    private final BloodDonorProfileRepository donorRepository;
    private final BloodRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final AppProperties appProperties;

    public BloodDonorService(
            BloodDonorProfileRepository donorRepository,
            BloodRequestRepository requestRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService,
            AppProperties appProperties
    ) {
        this.donorRepository = donorRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.appProperties = appProperties;
    }

    @Transactional
    public DonorSearchResultDto upsertMyDonorProfile(Long userId, RegisterDonorRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        BloodGroup bg = BloodGroup.fromString(req.bloodGroup());

        if (req.lastDonationDate() != null && req.lastDonationDate().isAfter(LocalDate.now())) {
            throw new BadRequestException("Last donation date cannot be in the future.");
        }

        BloodDonorProfile profile = donorRepository.findByUserId(userId).orElseGet(() -> {
            BloodDonorProfile created = new BloodDonorProfile();
            created.setUser(user);
            return created;
        });

        profile.setBloodGroup(bg);
        profile.setLatitude(req.latitude());
        profile.setLongitude(req.longitude());
        profile.setAddress(req.address().trim());
        profile.setCity(req.city() != null ? req.city().trim() : user.getCity());
        profile.setAvailable(req.available());
        profile.setContactConsent(req.contactConsent());
        profile.setLastDonationDate(req.lastDonationDate());
        profile.setDisclaimerAcknowledged(req.disclaimerAcknowledged());

        BloodDonorProfile saved = donorRepository.save(profile);
        auditService.log(user, "BLOOD_DONOR_PROFILE_SAVED", "BLOOD_DONOR", saved.getId(),
                "Registered/updated blood donor profile (" + bg.getLabel() + ")");
        return toSearchDto(saved, 0.0);
    }

    public DonorSearchResultDto getMyDonorProfile(Long userId) {
        return donorRepository.findByUserId(userId)
                .map(profile -> toSearchDto(profile, 0.0))
                .orElse(null);
    }

    public List<DonorSearchResultDto> searchNearbyDonors(
            String bloodGroupStr, double latitude, double longitude, double radiusKm, Long excludeUserId) {
        double maxRadius = radiusKm > 0 ? Math.min(radiusKm, 200.0) : 25.0;
        List<BloodDonorProfile> candidates;
        if (bloodGroupStr != null && !bloodGroupStr.isBlank()) {
            BloodGroup bg = BloodGroup.fromString(bloodGroupStr);
            candidates = donorRepository.findByBloodGroupAndAvailableTrue(bg);
        } else {
            candidates = donorRepository.findByAvailableTrue();
        }

        return candidates.stream()
                .filter(d -> !d.getUser().getId().equals(excludeUserId))
                .map(d -> new ScoredDonor(d, GeoUtils.distanceKm(latitude, longitude, d.getLatitude(), d.getLongitude())))
                .filter(sd -> sd.distanceKm() <= maxRadius)
                .sorted(Comparator.comparingDouble(ScoredDonor::distanceKm))
                .map(sd -> toSearchDto(sd.profile(), sd.distanceKm()))
                .toList();
    }

    @Transactional
    public BloodRequestResponseDto createBloodRequest(Long requesterId, CreateBloodRequestDto req) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        BloodGroup bg = BloodGroup.fromString(req.bloodGroup());

        BloodDonorProfile targetDonor = null;
        if (req.donorProfileId() != null) {
            targetDonor = donorRepository.findById(req.donorProfileId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected donor profile not found."));
            if (targetDonor.getUser().getId().equals(requesterId)) {
                throw new BadRequestException("You cannot send a blood request to yourself.");
            }
        }

        BloodRequest br = new BloodRequest();
        br.setRequester(requester);
        br.setDonorProfile(targetDonor);
        br.setBloodGroup(bg);
        br.setUnitsNeeded(req.unitsNeeded());
        br.setUrgency(req.urgency() != null ? req.urgency() : EmergencySeverity.HIGH);
        br.setHospitalName(req.hospitalName().trim());
        br.setAddress(req.address().trim());
        br.setLatitude(req.latitude());
        br.setLongitude(req.longitude());
        br.setNotes(req.notes());
        br.setStatus(BloodRequestStatus.OPEN);
        br.setContactDisclosed(false);

        BloodRequest saved = requestRepository.save(br);

        if (targetDonor != null) {
            notificationService.notifyUser(
                    targetDonor.getUser(),
                    "Blood Donation Coordination Request (" + bg.getLabel() + ")",
                    requester.getFullName() + " requested " + req.unitsNeeded() + " unit(s) at " + req.hospitalName()
                            + ". Accept only if you consent to share your contact details.",
                    NotificationType.BLOOD_REQUEST,
                    "BLOOD_REQUEST",
                    saved.getId(),
                    "/blood-donors"
            );
        }

        auditService.log(requester, "BLOOD_REQUEST_CREATED", "BLOOD_REQUEST", saved.getId(),
                "Requested " + req.unitsNeeded() + " units of " + bg.getLabel());
        return toRequestDto(saved);
    }

    public List<BloodRequestResponseDto> getMyOutgoingRequests(Long userId) {
        return requestRepository.findByRequesterIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toRequestDto)
                .toList();
    }

    public List<BloodRequestResponseDto> getIncomingRequestsForDonor(Long userId) {
        BloodDonorProfile profile = donorRepository.findByUserId(userId).orElse(null);
        if (profile == null) return List.of();
        return requestRepository.findByDonorProfileIdOrderByCreatedAtDesc(profile.getId()).stream()
                .map(this::toRequestDto)
                .toList();
    }

    @Transactional
    public BloodRequestResponseDto respondToBloodRequest(Long requestId, Long donorUserId, BloodRequestStatus decision) {
        BloodRequest br = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Blood request not found."));
        if (br.getDonorProfile() == null || !br.getDonorProfile().getUser().getId().equals(donorUserId)) {
            throw new BadRequestException("You are not authorized to respond to this blood request.");
        }
        if (decision != BloodRequestStatus.ACCEPTED && decision != BloodRequestStatus.DECLINED
                && decision != BloodRequestStatus.FULFILLED) {
            throw new BadRequestException("Allowed decisions: ACCEPTED, DECLINED, or FULFILLED.");
        }

        br.setStatus(decision);
        if (decision == BloodRequestStatus.ACCEPTED && br.getDonorProfile().isContactConsent()) {
            br.setContactDisclosed(true);
        }
        if (decision == BloodRequestStatus.FULFILLED) {
            br.getDonorProfile().setLastDonationDate(LocalDate.now());
            donorRepository.save(br.getDonorProfile());
        }
        BloodRequest saved = requestRepository.save(br);

        notificationService.notifyUser(
                br.getRequester(),
                "Blood Request Update: " + decision.name(),
                "Donor responded with status " + decision.name() + " for " + br.getBloodGroup().getLabel()
                        + " at " + br.getHospitalName() + ".",
                NotificationType.BLOOD_REQUEST,
                "BLOOD_REQUEST",
                saved.getId(),
                "/blood-donors"
        );

        return toRequestDto(saved);
    }

    private DonorSearchResultDto toSearchDto(BloodDonorProfile d, double distanceKm) {
        int minDays = appProperties.getBloodDonor().getMinIntervalDays();
        long daysSince = d.getLastDonationDate() != null
                ? ChronoUnit.DAYS.between(d.getLastDonationDate(), LocalDate.now())
                : minDays;
        boolean intervalPassed = d.getLastDonationDate() == null || daysSince >= minDays;
        String note = d.getLastDonationDate() == null
                ? "No recent donation recorded; medical screening still required."
                : (intervalPassed
                    ? "Minimum " + minDays + "-day interval met (" + daysSince + " days since last donation)."
                    : "Within " + minDays + "-day cooldown (" + daysSince + " days since last donation).");

        // Never disclose phone/email in discovery listings
        return new DonorSearchResultDto(
                d.getId(),
                d.getUser().getFullName(),
                d.getBloodGroup().getLabel(),
                d.getCity(),
                d.getAddress(),
                d.getLatitude(),
                d.getLongitude(),
                distanceKm,
                d.isAvailable(),
                d.isContactConsent(),
                d.getLastDonationDate(),
                intervalPassed,
                daysSince,
                note,
                BloodDonorDtos.MEDICAL_DISCLAIMER
        );
    }

    private BloodRequestResponseDto toRequestDto(BloodRequest br) {
        boolean disclose = br.isContactDisclosed() && br.getDonorProfile() != null
                && br.getDonorProfile().isContactConsent();
        return new BloodRequestResponseDto(
                br.getId(),
                br.getRequester().getId(),
                br.getRequester().getFullName(),
                br.getDonorProfile() != null ? br.getDonorProfile().getId() : null,
                br.getDonorProfile() != null ? br.getDonorProfile().getUser().getFullName() : null,
                disclose ? br.getDonorProfile().getUser().getPhone() : null,
                disclose ? br.getDonorProfile().getUser().getEmail() : null,
                br.getBloodGroup().getLabel(),
                br.getUnitsNeeded(),
                br.getUrgency(),
                br.getHospitalName(),
                br.getAddress(),
                br.getLatitude(),
                br.getLongitude(),
                br.getNotes(),
                br.getStatus(),
                disclose,
                br.getCreatedAt(),
                br.getUpdatedAt()
        );
    }

    private record ScoredDonor(BloodDonorProfile profile, double distanceKm) {}
}
