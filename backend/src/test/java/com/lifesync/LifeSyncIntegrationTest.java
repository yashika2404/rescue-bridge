package com.lifesync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifesync.assignment.Assignment;
import com.lifesync.assignment.AssignmentRepository;
import com.lifesync.assignment.AssignmentService;
import com.lifesync.assignment.AssignmentStatus;
import com.lifesync.user.AccountStatus;
import com.lifesync.user.Role;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.VerificationStatus;
import com.lifesync.volunteer.VolunteerProfile;
import com.lifesync.volunteer.VolunteerProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static java.util.Map.entry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LifeSyncIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private VolunteerProfileRepository volunteerProfileRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private AssignmentService assignmentService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void fullWorkflowAuthMatchingReassignmentRbacBloodAndTransport() throws Exception {
        // 1. Seed Admin user directly in test DB
        User admin = new User();
        admin.setFullName("Test Admin");
        admin.setEmail("admin.test@lifesync.org");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.setRole(Role.ADMIN);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(admin);

        // 2. Register Citizen
        String citizenToken = registerAndGetToken(Map.of(
                "fullName", "Citizen Test",
                "email", "citizen.test@lifesync.org",
                "password", "CitizenPass123!",
                "phone", "+919111111111",
                "role", "CITIZEN",
                "latitude", 28.6139,
                "longitude", 77.2090,
                "address", "Connaught Place",
                "city", "New Delhi"
        ));

        // Duplicate email must return 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dup",
                                "email", "citizen.test@lifesync.org",
                                "password", "CitizenPass123!",
                                "role", "CITIZEN"
                        ))))
                .andExpect(status().isConflict());

        // Citizen cannot access Admin endpoint (403 Forbidden)
        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        // 3. Register two volunteers
        String vol1Token = registerAndGetToken(Map.ofEntries(
                entry("fullName", "Volunteer One"),
                entry("email", "vol1.test@lifesync.org"),
                entry("password", "Volunteer123!"),
                entry("phone", "+919222222222"),
                entry("role", "VOLUNTEER"),
                entry("latitude", 28.6150),
                entry("longitude", 77.2100),
                entry("address", "Near CP"),
                entry("city", "New Delhi"),
                entry("serviceRadiusKm", 20.0),
                entry("vehicleType", "SUV"),
                entry("skillCodes", List.of("FIRST_AID", "TRAUMA_CARE", "DEFENSIVE_DRIVING"))
        ));

        String vol2Token = registerAndGetToken(Map.ofEntries(
                entry("fullName", "Volunteer Two"),
                entry("email", "vol2.test@lifesync.org"),
                entry("password", "Volunteer123!"),
                entry("phone", "+919333333333"),
                entry("role", "VOLUNTEER"),
                entry("latitude", 28.6220),
                entry("longitude", 77.2150),
                entry("address", "Janpath"),
                entry("city", "New Delhi"),
                entry("serviceRadiusKm", 20.0),
                entry("vehicleType", "Sedan"),
                entry("skillCodes", List.of("FIRST_AID", "DEFENSIVE_DRIVING"))
        ));

        // 4. Login as Admin and verify both volunteers
        String adminToken = loginAndGetToken("admin.test@lifesync.org", "AdminPass123!");
        List<VolunteerProfile> profiles = volunteerProfileRepository.findAll();
        assertThat(profiles).hasSize(2);

        for (VolunteerProfile vp : profiles) {
            mockMvc.perform(patch("/api/admin/volunteers/" + vp.getId() + "/verify")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "status", "VERIFIED",
                                    "notes", "Approved in integration test"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));
        }

        // 5. Citizen reports a Road Accident emergency -> Matching Engine auto-assigns Volunteer One
        MvcResult emgResult = mockMvc.perform(post("/api/emergencies")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryCode", "ROAD_ACCIDENT",
                                "title", "Two-wheeler collision near Connaught Place",
                                "description", "Rider fell with minor bleeding, traffic slowing down. Need first aid and scene support.",
                                "severity", "HIGH",
                                "latitude", 28.6139,
                                "longitude", 77.2090,
                                "address", "Outer Circle CP, New Delhi",
                                "area", "Connaught Place"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.emergency.status").value("VOLUNTEER_ASSIGNED"))
                .andExpect(jsonPath("$.data.activeAssignment.volunteerName").value("Volunteer One"))
                .andReturn();

        JsonNode emgJson = objectMapper.readTree(emgResult.getResponse().getContentAsString());
        long emergencyId = emgJson.path("data").path("emergency").path("id").asLong();
        long firstAssignmentId = emgJson.path("data").path("activeAssignment").path("id").asLong();

        // 6. Volunteer One rejects -> Automatic Reassignment assigns Volunteer Two!
        mockMvc.perform(post("/api/assignments/" + firstAssignmentId + "/reject")
                        .header("Authorization", "Bearer " + vol1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Stuck in traffic"))))
                .andExpect(status().isOk());

        MvcResult afterReject = mockMvc.perform(get("/api/emergencies/" + emergencyId)
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeAssignment.volunteerName").value("Volunteer Two"))
                .andExpect(jsonPath("$.data.activeAssignment.attemptNumber").value(2))
                .andReturn();

        long secondAssignmentId = objectMapper.readTree(afterReject.getResponse().getContentAsString())
                .path("data").path("activeAssignment").path("id").asLong();

        // 7. Volunteer Two accepts, marks IN_PROGRESS, then COMPLETED
        mockMvc.perform(post("/api/assignments/" + secondAssignmentId + "/accept")
                        .header("Authorization", "Bearer " + vol2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        mockMvc.perform(patch("/api/assignments/" + secondAssignmentId + "/status")
                        .header("Authorization", "Bearer " + vol2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS", "notes", "On scene"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/assignments/" + secondAssignmentId + "/status")
                        .header("Authorization", "Bearer " + vol2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED", "notes", "Citizen safe"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 8. Citizen submits feedback
        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "emergencyId", emergencyId,
                                "rating", 5,
                                "comment", "Quick and calm response",
                                "responseHelpful", true
                        ))))
                .andExpect(status().isCreated());

        // 9. Timeout-based reassignment verification on a second emergency
        MvcResult emg2 = mockMvc.perform(post("/api/emergencies")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryCode", "FIRST_AID_ASSISTANCE",
                                "title", "Heat exhaustion at park",
                                "description", "Citizen feeling dizzy, needs water and first aid check.",
                                "severity", "MEDIUM",
                                "latitude", 28.6140,
                                "longitude", 77.2091,
                                "address", "Central Park CP",
                                "area", "Connaught Place"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long emg2AssignId = objectMapper.readTree(emg2.getResponse().getContentAsString())
                .path("data").path("activeAssignment").path("id").asLong();

        Assignment pendingAssign = assignmentRepository.findById(emg2AssignId).orElseThrow();
        pendingAssign.setExpiresAt(Instant.now().minusSeconds(10));
        assignmentRepository.save(pendingAssign);
        assignmentService.handleTimedOutAssignment(emg2AssignId);

        Assignment timedOutCheck = assignmentRepository.findById(emg2AssignId).orElseThrow();
        assertThat(timedOutCheck.getStatus()).isEqualTo(AssignmentStatus.TIMED_OUT);

        // 10. Blood donor registration, privacy-safe search, and transport request
        mockMvc.perform(post("/api/blood-donors/profile")
                        .header("Authorization", "Bearer " + vol1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bloodGroup", "O+",
                                "latitude", 28.6150,
                                "longitude", 77.2100,
                                "address", "Connaught Place",
                                "city", "New Delhi",
                                "available", true,
                                "contactConsent", true,
                                "lastDonationDate", LocalDate.now().minusDays(120).toString(),
                                "disclaimerAcknowledged", true
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/blood-donors/search")
                        .param("bloodGroup", "O+")
                        .param("latitude", "28.6139")
                        .param("longitude", "77.2090")
                        .param("radiusKm", "10")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].bloodGroup").value("O+"))
                .andExpect(jsonPath("$.data[0].intervalCheckPassed").value(true));

        mockMvc.perform(post("/api/transport/requests")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "pickupAddress", "CP Block A",
                                "pickupLat", 28.6139,
                                "pickupLng", 77.2090,
                                "destinationAddress", "AIIMS Hospital",
                                "destinationLat", 28.5672,
                                "destinationLng", 77.2100,
                                "transportRequirement", "STANDARD_CAR",
                                "passengerCount", 1,
                                "additionalNotes", "Need ride for clinic checkup"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"));

        // 11. Admin analytics reflects real DB counts
        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCitizens").value(1))
                .andExpect(jsonPath("$.data.verifiedVolunteers").value(2))
                .andExpect(jsonPath("$.data.resolvedEmergencies").value(1));
    }

    private String registerAndGetToken(Map<String, Object> body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }
}
