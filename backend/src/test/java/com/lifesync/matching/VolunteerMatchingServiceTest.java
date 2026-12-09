package com.lifesync.matching;

import com.lifesync.assignment.AssignmentHistoryRepository;
import com.lifesync.assignment.AssignmentRepository;
import com.lifesync.config.AppProperties;
import com.lifesync.emergency.*;
import com.lifesync.notification.NotificationService;
import com.lifesync.user.AccountStatus;
import com.lifesync.user.Role;
import com.lifesync.user.User;
import com.lifesync.volunteer.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VolunteerMatchingServiceTest {

    @Mock private VolunteerProfileRepository volunteerProfileRepository;
    @Mock private AssignmentRepository assignmentRepository;
    @Mock private AssignmentHistoryRepository assignmentHistoryRepository;
    @Mock private EmergencyRepository emergencyRepository;
    @Mock private EmergencyLogRepository emergencyLogRepository;
    @Mock private NotificationService notificationService;
    @Mock private SimpMessagingTemplate messagingTemplate;

    private VolunteerMatchingService matchingService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        matchingService = new VolunteerMatchingService(
                volunteerProfileRepository,
                assignmentRepository,
                assignmentHistoryRepository,
                emergencyRepository,
                emergencyLogRepository,
                notificationService,
                messagingTemplate,
                props
        );
    }

    @Test
    void ranksSkillMatchedNearbyAvailableVolunteerHighestAndExcludesIneligible() {
        User reporter = buildUser(1L, "Citizen", 28.6139, 77.2090, Role.CITIZEN);
        VolunteerSkill firstAid = new VolunteerSkill("FIRST_AID", "First Aid", "");
        VolunteerSkill trauma = new VolunteerSkill("TRAUMA_CARE", "Trauma", "");
        VolunteerSkill driving = new VolunteerSkill("DEFENSIVE_DRIVING", "Driving", "");

        EmergencyCategory cat = new EmergencyCategory();
        cat.setId(1L);
        cat.setCode("ROAD_ACCIDENT");
        cat.setName("Road Accident");
        cat.setRequiredSkills(Set.of(firstAid, trauma));

        Emergency emg = new Emergency();
        emg.setId(100L);
        emg.setEmergencyCode("LS-TEST1");
        emg.setReporter(reporter);
        emg.setCategory(cat);
        emg.setLatitude(28.6139);
        emg.setLongitude(77.2090);
        emg.setSeverity(EmergencySeverity.CRITICAL);

        // Candidate A: exact skills, 1.0 km away, AVAILABLE_NOW, high reliability
        VolunteerProfile candA = buildVolunteer(10L, 11L, "Alice", 28.6200, 77.2150, 15.0,
                95.0, true, AvailabilityStatus.AVAILABLE_NOW, Set.of(firstAid, trauma));

        // Candidate B: partial skills, 5.0 km away, ON_CALL
        VolunteerProfile candB = buildVolunteer(20L, 21L, "Bob", 28.6550, 77.2300, 15.0,
                80.0, true, AvailabilityStatus.ON_CALL, Set.of(driving));

        // Candidate C: outside service radius (40+ km away, radius 5 km) -> excluded
        VolunteerProfile candOutOfRadius = buildVolunteer(30L, 31L, "FarVol", 28.9900, 77.6000, 5.0,
                99.0, true, AvailabilityStatus.AVAILABLE_NOW, Set.of(firstAid, trauma));

        // Candidate D: offline -> excluded
        VolunteerProfile candOffline = buildVolunteer(40L, 41L, "OfflineVol", 28.6140, 77.2095, 20.0,
                99.0, false, AvailabilityStatus.OFFLINE, Set.of(firstAid, trauma));

        // Candidate E: maxed workload -> excluded
        VolunteerProfile candBusyWorkload = buildVolunteer(50L, 51L, "OverloadedVol", 28.6145, 77.2092, 20.0,
                99.0, true, AvailabilityStatus.AVAILABLE_NOW, Set.of(firstAid, trauma));

        when(volunteerProfileRepository.findEligibleCandidates(VerificationStatus.VERIFIED, AccountStatus.ACTIVE))
                .thenReturn(List.of(candB, candOutOfRadius, candOffline, candBusyWorkload, candA));

        when(assignmentRepository.countByVolunteerProfileIdAndStatusIn(eq(10L), any())).thenReturn(0L);
        when(assignmentRepository.countByVolunteerProfileIdAndStatusIn(eq(20L), any())).thenReturn(1L);
        when(assignmentRepository.countByVolunteerProfileIdAndStatusIn(eq(50L), any())).thenReturn(3L);

        List<ScoredCandidate> ranked = matchingService.rankEligibleVolunteers(emg, Set.of());

        assertThat(ranked).hasSize(2);
        assertThat(ranked.get(0).volunteerProfile().getId()).isEqualTo(10L);
        assertThat(ranked.get(0).matchScore()).isGreaterThan(ranked.get(1).matchScore());
        assertThat(ranked.get(0).matchedSkills()).containsExactlyInAnyOrder("FIRST_AID", "TRAUMA_CARE");
        assertThat(ranked.get(0).explanation()).contains("Match").contains("Matched skills");
    }

    @Test
    void excludesPreviouslyAttemptedVolunteers() {
        User reporter = buildUser(1L, "Citizen", 28.6139, 77.2090, Role.CITIZEN);
        VolunteerSkill firstAid = new VolunteerSkill("FIRST_AID", "First Aid", "");
        EmergencyCategory cat = new EmergencyCategory();
        cat.setId(1L);
        cat.setCode("FIRST_AID_ASSISTANCE");
        cat.setName("First Aid");
        cat.setRequiredSkills(Set.of(firstAid));

        Emergency emg = new Emergency();
        emg.setId(101L);
        emg.setReporter(reporter);
        emg.setCategory(cat);
        emg.setLatitude(28.6139);
        emg.setLongitude(77.2090);

        VolunteerProfile cand1 = buildVolunteer(10L, 11L, "Vol1", 28.6145, 77.2095, 10.0,
                90.0, true, AvailabilityStatus.AVAILABLE_NOW, Set.of(firstAid));
        VolunteerProfile cand2 = buildVolunteer(20L, 21L, "Vol2", 28.6200, 77.2150, 10.0,
                85.0, true, AvailabilityStatus.AVAILABLE_NOW, Set.of(firstAid));

        when(volunteerProfileRepository.findEligibleCandidates(VerificationStatus.VERIFIED, AccountStatus.ACTIVE))
                .thenReturn(List.of(cand1, cand2));
        when(assignmentRepository.countByVolunteerProfileIdAndStatusIn(eq(20L), any())).thenReturn(0L);

        List<ScoredCandidate> ranked = matchingService.rankEligibleVolunteers(emg, Set.of(10L));

        assertThat(ranked).hasSize(1);
        assertThat(ranked.get(0).volunteerProfile().getId()).isEqualTo(20L);
    }

    private User buildUser(Long id, String name, double lat, double lng, Role role) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        u.setEmail(name.toLowerCase() + "@test.org");
        u.setRole(role);
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setLatitude(lat);
        u.setLongitude(lng);
        return u;
    }

    private VolunteerProfile buildVolunteer(
            Long vpId, Long userId, String name, double lat, double lng, double radiusKm,
            double reliability, boolean available, AvailabilityStatus status, Set<VolunteerSkill> skills
    ) {
        User u = buildUser(userId, name, lat, lng, Role.VOLUNTEER);
        VolunteerProfile vp = new VolunteerProfile();
        vp.setId(vpId);
        vp.setUser(u);
        vp.setVerificationStatus(VerificationStatus.VERIFIED);
        vp.setServiceRadiusKm(radiusKm);
        vp.setReliabilityScore(reliability);
        vp.setSkills(skills);

        VolunteerAvailability avail = new VolunteerAvailability();
        avail.setVolunteerProfile(vp);
        avail.setAvailable(available);
        avail.setStatus(status);
        avail.setCurrentLatitude(lat);
        avail.setCurrentLongitude(lng);
        vp.setAvailability(avail);
        return vp;
    }
}
