package com.lifesync.config;

import com.lifesync.blooddonor.BloodDonorProfile;
import com.lifesync.blooddonor.BloodDonorProfileRepository;
import com.lifesync.blooddonor.BloodGroup;
import com.lifesync.emergency.EmergencyCategory;
import com.lifesync.emergency.EmergencyCategoryRepository;
import com.lifesync.emergency.EmergencySeverity;
import com.lifesync.user.AccountStatus;
import com.lifesync.user.Role;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final VolunteerSkillRepository skillRepository;
    private final EmergencyCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final VolunteerAvailabilityRepository availabilityRepository;
    private final BloodDonorProfileRepository bloodDonorProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public DataInitializer(
            VolunteerSkillRepository skillRepository,
            EmergencyCategoryRepository categoryRepository,
            UserRepository userRepository,
            VolunteerProfileRepository volunteerProfileRepository,
            VolunteerAvailabilityRepository availabilityRepository,
            BloodDonorProfileRepository bloodDonorProfileRepository,
            PasswordEncoder passwordEncoder,
            AppProperties appProperties
    ) {
        this.skillRepository = skillRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.availabilityRepository = availabilityRepository;
        this.bloodDonorProfileRepository = bloodDonorProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, VolunteerSkill> skills = seedSkills();
        seedCategories(skills);

        if (appProperties.getSeed().isDemoAccounts()) {
            seedDemoUsers(skills);
        }
    }

    private Map<String, VolunteerSkill> seedSkills() {
        List<VolunteerSkill> defaults = List.of(
                new VolunteerSkill("FIRST_AID", "First Aid & CPR", "Basic life support, CPR, and wound stabilization"),
                new VolunteerSkill("PARAMEDIC", "Medical / Paramedic Support", "Medical triage, vitals monitoring, and clinical first response"),
                new VolunteerSkill("TRAUMA_CARE", "Trauma & Accident Response", "Road accident stabilization and trauma scene safety"),
                new VolunteerSkill("RESCUE_OPS", "Search & Rescue Operations", "Disaster evacuation and community rescue operations"),
                new VolunteerSkill("DEFENSIVE_DRIVING", "Emergency Transport Driving", "Safe urgent community citizen transport"),
                new VolunteerSkill("PATIENT_TRANSPORT", "Patient Mobility Assistance", "Wheelchair/stretcher support and hospital drop-off"),
                new VolunteerSkill("BLOOD_COORDINATION", "Blood Donor & Logistics", "Urgent blood bank coordination and donor mobilization"),
                new VolunteerSkill("DISASTER_RELIEF", "Disaster Relief & Supplies", "Shelter setup and relief coordination"),
                new VolunteerSkill("COMMUNITY_SUPPORT", "General Community Assistance", "Neighborhood coordination and urgent help")
        );

        Map<String, VolunteerSkill> map = new HashMap<>();
        for (VolunteerSkill item : defaults) {
            VolunteerSkill saved = skillRepository.findByCodeIgnoreCase(item.getCode())
                    .orElseGet(() -> skillRepository.save(item));
            map.put(saved.getCode(), saved);
        }
        return map;
    }

    private void seedCategories(Map<String, VolunteerSkill> skills) {
        createCategoryIfMissing("MEDICAL_EMERGENCY", "Medical Emergency",
                "Urgent medical support coordination while professional EMS (112/911) is contacted.",
                EmergencySeverity.CRITICAL, skills, "PARAMEDIC", "FIRST_AID", "PATIENT_TRANSPORT");

        createCategoryIfMissing("ROAD_ACCIDENT", "Road Accident",
                "Traffic collision scene coordination, traffic safety, and trauma first-aid support.",
                EmergencySeverity.CRITICAL, skills, "TRAUMA_CARE", "FIRST_AID", "DEFENSIVE_DRIVING");

        createCategoryIfMissing("BLOOD_REQUIREMENT", "Blood Requirement",
                "Urgent blood unit coordination and nearby eligible donor mobilization.",
                EmergencySeverity.HIGH, skills, "BLOOD_COORDINATION", "DEFENSIVE_DRIVING");

        createCategoryIfMissing("EMERGENCY_TRANSPORT", "Emergency Transportation",
                "Urgent community ride assistance to clinics or safe zones (not an ambulance substitute).",
                EmergencySeverity.HIGH, skills, "DEFENSIVE_DRIVING", "PATIENT_TRANSPORT");

        createCategoryIfMissing("DISASTER_ASSISTANCE", "Disaster Assistance",
                "Flood, storm, fire evacuation, and disaster relief coordination.",
                EmergencySeverity.CRITICAL, skills, "RESCUE_OPS", "DISASTER_RELIEF", "FIRST_AID");

        createCategoryIfMissing("FIRST_AID_ASSISTANCE", "First-Aid Assistance",
                "Immediate non-critical first aid, CPR, or injury stabilization.",
                EmergencySeverity.HIGH, skills, "FIRST_AID", "PARAMEDIC");

        createCategoryIfMissing("GENERAL_COMMUNITY_HELP", "General Community Help",
                "Neighborhood safety, stranded citizen support, or urgent community assistance.",
                EmergencySeverity.MEDIUM, skills, "COMMUNITY_SUPPORT", "FIRST_AID");
    }

    private void createCategoryIfMissing(
            String code, String name, String desc, EmergencySeverity severity,
            Map<String, VolunteerSkill> skills, String... skillCodes
    ) {
        if (categoryRepository.findByCodeIgnoreCase(code).isPresent()) {
            return;
        }
        EmergencyCategory cat = new EmergencyCategory();
        cat.setCode(code);
        cat.setName(name);
        cat.setDescription(desc);
        cat.setDefaultSeverity(severity);
        cat.setActive(true);
        Set<VolunteerSkill> reqSkills = new HashSet<>();
        for (String sc : skillCodes) {
            if (skills.containsKey(sc)) {
                reqSkills.add(skills.get(sc));
            }
        }
        cat.setRequiredSkills(reqSkills);
        categoryRepository.save(cat);
    }

    private void seedDemoUsers(Map<String, VolunteerSkill> skills) {
        createUserIfMissing("System Administrator", "admin@rescuebridge.org", "Admin@1234",
                "+91-9000000001", Role.ADMIN, 28.6139, 77.2090, "Connaught Place, New Delhi", "New Delhi");

        User citizen = createUserIfMissing("Aarav Sharma", "citizen@rescuebridge.org", "Citizen@1234",
                "+91-9000000002", Role.CITIZEN, 28.6129, 77.2295, "India Gate Circle, New Delhi", "New Delhi");

        User vol1 = createUserIfMissing("Dr. Meera Nair", "volunteer1@rescuebridge.org", "Volunteer@1234",
                "+91-9000000003", Role.VOLUNTEER, 28.6210, 77.2180, "Janpath Road, New Delhi", "New Delhi");

        User vol2 = createUserIfMissing("Rohan Verma", "volunteer2@rescuebridge.org", "Volunteer@1234",
                "+91-9000000004", Role.VOLUNTEER, 28.6304, 77.2177, "Rajiv Chowk, New Delhi", "New Delhi");

        User volPending = createUserIfMissing("Priya Kapoor", "volunteer.pending@rescuebridge.org", "Volunteer@1234",
                "+91-9000000005", Role.VOLUNTEER, 28.5921, 77.2410, "Lajpat Nagar, New Delhi", "New Delhi");

        ensureVolunteerProfile(vol1, VerificationStatus.VERIFIED, 20.0, 92.0,
                "Red Cross Certified Paramedic & First-Aid Responder", "SUV - White", "DL-01-LS-4421",
                skills, "FIRST_AID", "PARAMEDIC", "TRAUMA_CARE", "PATIENT_TRANSPORT");

        ensureVolunteerProfile(vol2, VerificationStatus.VERIFIED, 25.0, 86.0,
                "Community Rescue & Defensive Driver Certified", "Sedan - Silver", "DL-04-LS-8810",
                skills, "DEFENSIVE_DRIVING", "PATIENT_TRANSPORT", "RESCUE_OPS", "DISASTER_RELIEF", "COMMUNITY_SUPPORT", "BLOOD_COORDINATION");

        ensureVolunteerProfile(volPending, VerificationStatus.PENDING, 15.0, 75.0,
                "St. John Ambulance First-Aid Certificate", null, null,
                skills, "FIRST_AID", "COMMUNITY_SUPPORT");

        if (citizen != null && bloodDonorProfileRepository.findByUserId(vol2.getId()).isEmpty()) {
            BloodDonorProfile donor = new BloodDonorProfile();
            donor.setUser(vol2);
            donor.setBloodGroup(BloodGroup.O_POS);
            donor.setLatitude(28.6304);
            donor.setLongitude(77.2177);
            donor.setAddress("Rajiv Chowk, New Delhi");
            donor.setCity("New Delhi");
            donor.setAvailable(true);
            donor.setContactConsent(true);
            donor.setLastDonationDate(LocalDate.now().minusDays(120));
            donor.setDisclaimerAcknowledged(true);
            bloodDonorProfileRepository.save(donor);
        }
        log.info("Rescue Bridge initialization complete (reference categories, skills, and demo accounts verified).");
    }

    private User createUserIfMissing(
            String name, String email, String rawPassword, String phone, Role role,
            double lat, double lng, String address, String city
    ) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setFullName(name);
            u.setEmail(email);
            u.setPasswordHash(passwordEncoder.encode(rawPassword));
            u.setPhone(phone);
            u.setRole(role);
            u.setAccountStatus(AccountStatus.ACTIVE);
            u.setLatitude(lat);
            u.setLongitude(lng);
            u.setAddress(address);
            u.setCity(city);
            return userRepository.save(u);
        });
    }

    private void ensureVolunteerProfile(
            User user, VerificationStatus status, double radiusKm, double reliability,
            String cert, String vehicleType, String vehiclePlate,
            Map<String, VolunteerSkill> skills, String... skillCodes
    ) {
        if (volunteerProfileRepository.findByUserId(user.getId()).isPresent()) {
            return;
        }
        VolunteerProfile vp = new VolunteerProfile();
        vp.setUser(user);
        vp.setVerificationStatus(status);
        if (status == VerificationStatus.VERIFIED) {
            vp.setVerifiedAt(Instant.now());
            vp.setVerificationNotes("Verified during initial system setup.");
        }
        vp.setServiceRadiusKm(radiusKm);
        vp.setReliabilityScore(reliability);
        vp.setCertificationSummary(cert);
        vp.setVehicleType(vehicleType);
        vp.setVehiclePlate(vehiclePlate);
        Set<VolunteerSkill> set = new HashSet<>();
        for (String sc : skillCodes) {
            if (skills.containsKey(sc)) set.add(skills.get(sc));
        }
        vp.setSkills(set);
        VolunteerProfile saved = volunteerProfileRepository.save(vp);

        VolunteerAvailability avail = new VolunteerAvailability();
        avail.setVolunteerProfile(saved);
        avail.setAvailable(true);
        avail.setStatus(AvailabilityStatus.AVAILABLE_NOW);
        avail.setCurrentLatitude(user.getLatitude());
        avail.setCurrentLongitude(user.getLongitude());
        avail.setLocationLabel(user.getAddress());
        availabilityRepository.save(avail);
    }
}
