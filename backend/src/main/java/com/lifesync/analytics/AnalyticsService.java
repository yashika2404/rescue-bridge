package com.lifesync.analytics;

import com.lifesync.analytics.AnalyticsDtos.*;
import com.lifesync.emergency.Emergency;
import com.lifesync.emergency.EmergencyRepository;
import com.lifesync.emergency.EmergencyStatus;
import com.lifesync.user.Role;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.AvailabilityStatus;
import com.lifesync.volunteer.VerificationStatus;
import com.lifesync.volunteer.VolunteerProfile;
import com.lifesync.volunteer.VolunteerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final List<EmergencyStatus> ACTIVE_STATUSES = List.of(
            EmergencyStatus.REPORTED,
            EmergencyStatus.UNDER_REVIEW,
            EmergencyStatus.MATCHING_VOLUNTEERS,
            EmergencyStatus.VOLUNTEER_ASSIGNED,
            EmergencyStatus.ACCEPTED,
            EmergencyStatus.IN_PROGRESS
    );

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM")
            .withZone(ZoneId.systemDefault());

    private final UserRepository userRepository;
    private final VolunteerProfileRepository volunteerRepository;
    private final EmergencyRepository emergencyRepository;

    public AnalyticsService(
            UserRepository userRepository,
            VolunteerProfileRepository volunteerRepository,
            EmergencyRepository emergencyRepository
    ) {
        this.userRepository = userRepository;
        this.volunteerRepository = volunteerRepository;
        this.emergencyRepository = emergencyRepository;
    }

    public AdminDashboardMetricsDto getDashboardMetrics() {
        long totalCitizens = userRepository.countByRole(Role.CITIZEN);
        long totalVolunteers = userRepository.countByRole(Role.VOLUNTEER);
        long verifiedVolunteers = volunteerRepository.countByVerificationStatus(VerificationStatus.VERIFIED);
        long availableVerified = volunteerRepository.countVerifiedAndAvailable();
        long pendingVerifications = volunteerRepository.countByVerificationStatus(VerificationStatus.PENDING);

        long activeEmergencies = emergencyRepository.countByStatusIn(ACTIVE_STATUSES);
        long resolvedEmergencies = emergencyRepository.countByStatus(EmergencyStatus.RESOLVED);
        long totalEmergencies = emergencyRepository.count();

        List<Emergency> allEmergencies = emergencyRepository.findAll();

        // Average response time (minutes from createdAt to acceptedAt)
        List<Long> responseMinutes = allEmergencies.stream()
                .filter(e -> e.getAcceptedAt() != null && e.getCreatedAt() != null)
                .map(e -> Math.max(0L, Duration.between(e.getCreatedAt(), e.getAcceptedAt()).toMinutes()))
                .toList();
        double avgResponseMinutes = responseMinutes.isEmpty() ? 0.0
                : Math.round(responseMinutes.stream().mapToLong(Long::longValue).average().orElse(0.0) * 10.0) / 10.0;

        // Volunteer acceptance & completion rates from real profile counters
        List<VolunteerProfile> allProfiles = volunteerRepository.findAll();
        int sumAssigned = allProfiles.stream().mapToInt(VolunteerProfile::getTotalAssigned).sum();
        int sumAccepted = allProfiles.stream().mapToInt(VolunteerProfile::getTotalAccepted).sum();
        int sumCompleted = allProfiles.stream().mapToInt(VolunteerProfile::getTotalCompleted).sum();

        double acceptanceRate = sumAssigned > 0
                ? Math.round((sumAccepted * 1000.0) / sumAssigned) / 10.0 : 0.0;
        double completionRate = sumAccepted > 0
                ? Math.round((sumCompleted * 1000.0) / sumAccepted) / 10.0 : 0.0;

        // Category distribution
        List<NameCountDto> categoryDist = allEmergencies.stream()
                .collect(Collectors.groupingBy(e -> e.getCategory().getName(), Collectors.counting()))
                .entrySet().stream()
                .map(e -> new NameCountDto(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(NameCountDto::count).reversed())
                .toList();

        // Area distribution
        List<NameCountDto> areaDist = allEmergencies.stream()
                .map(e -> (e.getArea() != null && !e.getArea().isBlank()) ? e.getArea() : "Unspecified")
                .collect(Collectors.groupingBy(a -> a, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new NameCountDto(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(NameCountDto::count).reversed())
                .limit(10)
                .toList();

        // Top reported addresses / locations
        List<NameCountDto> topLocations = allEmergencies.stream()
                .map(e -> e.getAddress() != null ? e.getAddress() : "Unknown")
                .collect(Collectors.groupingBy(a -> a, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new NameCountDto(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(NameCountDto::count).reversed())
                .limit(8)
                .toList();

        // Volunteer availability breakdown
        Map<String, Long> availCounts = new LinkedHashMap<>();
        for (AvailabilityStatus s : AvailabilityStatus.values()) {
            availCounts.put(s.name(), 0L);
        }
        for (VolunteerProfile vp : allProfiles) {
            String key = vp.getAvailability() != null
                    ? vp.getAvailability().getStatus().name()
                    : AvailabilityStatus.OFFLINE.name();
            availCounts.merge(key, 1L, Long::sum);
        }
        List<NameCountDto> availBreakdown = availCounts.entrySet().stream()
                .map(e -> new NameCountDto(e.getKey(), e.getValue()))
                .toList();

        // Monthly emergency trends
        Map<String, List<Emergency>> byMonth = allEmergencies.stream()
                .filter(e -> e.getCreatedAt() != null)
                .collect(Collectors.groupingBy(e -> MONTH_FMT.format(e.getCreatedAt())));
        List<MonthlyTrendDto> monthlyTrends = byMonth.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new MonthlyTrendDto(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().filter(em -> em.getStatus() == EmergencyStatus.RESOLVED).count()
                ))
                .toList();

        // Heatmap coordinates
        List<HeatmapPointDto> heatmapPoints = allEmergencies.stream()
                .map(e -> new HeatmapPointDto(
                        e.getId(),
                        e.getEmergencyCode(),
                        e.getCategory().getName(),
                        e.getSeverity().name(),
                        e.getStatus().name(),
                        e.getLatitude(),
                        e.getLongitude(),
                        e.getArea()
                ))
                .toList();

        return new AdminDashboardMetricsDto(
                totalCitizens,
                totalVolunteers,
                verifiedVolunteers,
                availableVerified,
                pendingVerifications,
                activeEmergencies,
                resolvedEmergencies,
                totalEmergencies,
                avgResponseMinutes,
                acceptanceRate,
                completionRate,
                categoryDist,
                areaDist,
                availBreakdown,
                topLocations,
                monthlyTrends,
                heatmapPoints
        );
    }
}
