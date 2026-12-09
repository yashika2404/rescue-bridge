package com.lifesync.transport;

import com.lifesync.analytics.AuditService;
import com.lifesync.common.GeoUtils;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.notification.NotificationService;
import com.lifesync.notification.NotificationType;
import com.lifesync.transport.TransportDtos.*;
import com.lifesync.user.AccountStatus;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TransportService {

    private final TransportRequestRepository transportRepository;
    private final VolunteerProfileRepository volunteerRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public TransportService(
            TransportRequestRepository transportRepository,
            VolunteerProfileRepository volunteerRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.transportRepository = transportRepository;
        this.volunteerRepository = volunteerRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<VolunteerDriverDto> findAvailableDrivers(double pickupLat, double pickupLng) {
        List<VolunteerProfile> verified = volunteerRepository.findEligibleCandidates(
                VerificationStatus.VERIFIED, AccountStatus.ACTIVE);

        return verified.stream()
                .filter(vp -> vp.getAvailability() != null && vp.getAvailability().isAvailable()
                        && vp.getAvailability().getStatus() != AvailabilityStatus.OFFLINE)
                .filter(vp -> {
                    boolean hasVehicle = vp.getVehicleType() != null && !vp.getVehicleType().isBlank();
                    boolean hasDrivingSkill = vp.getSkills().stream()
                            .anyMatch(s -> s.getCode().equals("DEFENSIVE_DRIVING")
                                    || s.getCode().equals("PATIENT_TRANSPORT"));
                    return hasVehicle || hasDrivingSkill;
                })
                .map(vp -> {
                    Double lat = vp.getAvailability().getCurrentLatitude() != null
                            ? vp.getAvailability().getCurrentLatitude() : vp.getUser().getLatitude();
                    Double lng = vp.getAvailability().getCurrentLongitude() != null
                            ? vp.getAvailability().getCurrentLongitude() : vp.getUser().getLongitude();
                    if (lat == null || lng == null) return null;
                    double dist = GeoUtils.distanceKm(pickupLat, pickupLng, lat, lng);
                    if (dist > vp.getServiceRadiusKm()) return null;
                    return new VolunteerDriverDto(
                            vp.getId(),
                            vp.getUser().getFullName(),
                            vp.getVehicleType() != null ? vp.getVehicleType() : "Community Vehicle",
                            vp.getVehiclePlate(),
                            dist,
                            vp.getReliabilityScore()
                    );
                })
                .filter(d -> d != null)
                .sorted(Comparator.comparingDouble(VolunteerDriverDto::distanceToPickupKm))
                .toList();
    }

    @Transactional
    public TransportRequestDto createTransportRequest(Long requesterId, CreateTransportRequest req) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        double distanceKm = GeoUtils.distanceKm(
                req.pickupLat(), req.pickupLng(), req.destinationLat(), req.destinationLng());

        TransportRequest tr = new TransportRequest();
        tr.setRequestCode("LS-TR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        tr.setRequester(requester);
        tr.setPickupAddress(req.pickupAddress().trim());
        tr.setPickupLat(req.pickupLat());
        tr.setPickupLng(req.pickupLng());
        tr.setDestinationAddress(req.destinationAddress().trim());
        tr.setDestinationLat(req.destinationLat());
        tr.setDestinationLng(req.destinationLng());
        tr.setTransportRequirement(req.transportRequirement());
        tr.setPassengerCount(req.passengerCount());
        tr.setAdditionalNotes(req.additionalNotes());
        tr.setEstimatedDistanceKm(distanceKm);
        tr.setStatus(TransportStatus.REQUESTED);

        List<VolunteerDriverDto> drivers = findAvailableDrivers(req.pickupLat(), req.pickupLng());
        if (!drivers.isEmpty()) {
            VolunteerProfile driver = volunteerRepository.findById(drivers.get(0).volunteerProfileId()).orElse(null);
            if (driver != null && !driver.getUser().getId().equals(requesterId)) {
                tr.setAssignedVolunteer(driver);
                tr.setStatus(TransportStatus.ASSIGNED);
            }
        }

        TransportRequest saved = transportRepository.save(tr);

        if (saved.getAssignedVolunteer() != null) {
            notificationService.notifyUser(
                    saved.getAssignedVolunteer().getUser(),
                    "Emergency Transport Request: " + saved.getRequestCode(),
                    "Pickup at " + saved.getPickupAddress() + " -> " + saved.getDestinationAddress()
                            + " (" + saved.getEstimatedDistanceKm() + " km).",
                    NotificationType.TRANSPORT_REQUEST,
                    "TRANSPORT",
                    saved.getId(),
                    "/transport"
            );
        }

        auditService.log(requester, "TRANSPORT_REQUESTED", "TRANSPORT", saved.getId(),
                "Created transport request " + saved.getRequestCode());
        return TransportRequestDto.from(saved);
    }

    public List<TransportRequestDto> getMyRequests(Long userId) {
        return transportRepository.findByRequesterIdOrderByCreatedAtDesc(userId).stream()
                .map(TransportRequestDto::from)
                .toList();
    }

    public List<TransportRequestDto> getVolunteerTransportJobs(Long volunteerUserId) {
        VolunteerProfile vp = volunteerRepository.findByUserId(volunteerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found."));
        return transportRepository.findByAssignedVolunteerIdOrderByCreatedAtDesc(vp.getId()).stream()
                .map(TransportRequestDto::from)
                .toList();
    }

    public List<TransportRequestDto> getOpenTransportRequests() {
        return transportRepository.findByStatusOrderByCreatedAtDesc(TransportStatus.REQUESTED).stream()
                .map(TransportRequestDto::from)
                .toList();
    }

    @Transactional
    public TransportRequestDto updateTransportStatus(Long id, Long actorUserId, TransportStatus nextStatus) {
        TransportRequest tr = transportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transport request not found."));

        boolean isRequester = tr.getRequester().getId().equals(actorUserId);
        VolunteerProfile actorVol = volunteerRepository.findByUserId(actorUserId).orElse(null);

        if (nextStatus == TransportStatus.CANCELLED && !isRequester) {
            throw new BadRequestException("Only the requester can cancel this transport request.");
        }
        if (nextStatus != TransportStatus.CANCELLED) {
            if (actorVol == null) {
                throw new BadRequestException("Only a verified volunteer driver can update trip status.");
            }
            if (tr.getAssignedVolunteer() == null && nextStatus == TransportStatus.ACCEPTED) {
                tr.setAssignedVolunteer(actorVol);
            } else if (tr.getAssignedVolunteer() == null || !tr.getAssignedVolunteer().getId().equals(actorVol.getId())) {
                throw new BadRequestException("You are not assigned to this transport request.");
            }
        }

        tr.setStatus(nextStatus);
        TransportRequest saved = transportRepository.save(tr);

        notificationService.notifyUser(
                saved.getRequester(),
                "Transport Status Update: " + saved.getRequestCode(),
                "Your community transport request is now " + nextStatus.name() + ".",
                NotificationType.TRANSPORT_REQUEST,
                "TRANSPORT",
                saved.getId(),
                "/transport"
        );
        return TransportRequestDto.from(saved);
    }
}
