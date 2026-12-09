package com.lifesync.auth;

import com.lifesync.analytics.AuditService;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ConflictException;
import com.lifesync.notification.NotificationService;
import com.lifesync.notification.NotificationType;
import com.lifesync.security.JwtTokenProvider;
import com.lifesync.security.UserPrincipal;
import com.lifesync.user.*;
import com.lifesync.volunteer.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final VolunteerAvailabilityRepository availabilityRepository;
    private final VolunteerSkillRepository skillRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            VolunteerProfileRepository volunteerProfileRepository,
            VolunteerAvailabilityRepository availabilityRepository,
            VolunteerSkillRepository skillRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtTokenProvider jwtTokenProvider,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.availabilityRepository = availabilityRepository;
        this.skillRepository = skillRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req.role() == Role.ADMIN) {
            throw new BadRequestException("Administrator accounts cannot be self-registered.");
        }
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email address already exists.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone());
        user.setRole(req.role());
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setLatitude(req.latitude() != null ? req.latitude() : 28.6139);
        user.setLongitude(req.longitude() != null ? req.longitude() : 77.2090);
        user.setAddress(req.address() != null ? req.address() : "Location pending update");
        user.setCity(req.city() != null ? req.city() : "New Delhi");

        User savedUser = userRepository.save(user);
        VerificationStatus verificationStatus = null;

        if (req.role() == Role.VOLUNTEER) {
            VolunteerProfile profile = new VolunteerProfile();
            profile.setUser(savedUser);
            profile.setVerificationStatus(VerificationStatus.PENDING);
            profile.setServiceRadiusKm(req.serviceRadiusKm() != null && req.serviceRadiusKm() > 0
                    ? Math.min(req.serviceRadiusKm(), 100.0) : 15.0);
            profile.setCertificationSummary(req.certificationSummary());
            profile.setGovernmentIdRef(req.governmentIdRef());
            profile.setVehicleType(req.vehicleType());
            profile.setVehiclePlate(req.vehiclePlate());
            profile.setReliabilityScore(75.0);

            Set<VolunteerSkill> skills = resolveSkills(req.skillCodes());
            profile.setSkills(skills);
            VolunteerProfile savedProfile = volunteerProfileRepository.save(profile);

            VolunteerAvailability availability = new VolunteerAvailability();
            availability.setVolunteerProfile(savedProfile);
            availability.setAvailable(true);
            availability.setStatus(AvailabilityStatus.AVAILABLE_NOW);
            availability.setCurrentLatitude(savedUser.getLatitude());
            availability.setCurrentLongitude(savedUser.getLongitude());
            availability.setLocationLabel(savedUser.getAddress());
            availabilityRepository.save(availability);

            verificationStatus = savedProfile.getVerificationStatus();

            notificationService.notifyAdmins(
                    "New Volunteer Verification Pending",
                    savedUser.getFullName() + " registered as a volunteer and requires credential review.",
                    NotificationType.VOLUNTEER_VERIFICATION,
                    "VOLUNTEER",
                    savedProfile.getId(),
                    "/admin/volunteers"
            );
        }

        auditService.log(savedUser, "USER_REGISTERED", "USER", savedUser.getId(),
                "Registered new " + savedUser.getRole() + " account");

        UserPrincipal principal = new UserPrincipal(savedUser);
        String token = jwtTokenProvider.generateToken(principal);
        return new AuthResponse(token, "Bearer", UserDto.from(savedUser), verificationStatus);
    }

    public AuthResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password())
        );
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new BadRequestException("User account not found."));

        VerificationStatus verificationStatus = null;
        if (user.getRole() == Role.VOLUNTEER) {
            verificationStatus = volunteerProfileRepository.findByUserId(user.getId())
                    .map(VolunteerProfile::getVerificationStatus)
                    .orElse(VerificationStatus.PENDING);
        }

        auditService.log(user, "USER_LOGIN", "USER", user.getId(), "User authenticated successfully");
        String token = jwtTokenProvider.generateToken(principal);
        return new AuthResponse(token, "Bearer", UserDto.from(user), verificationStatus);
    }

    public void logout(UserPrincipal principal) {
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(u ->
                    auditService.log(u, "USER_LOGOUT", "USER", u.getId(), "User signed out"));
        }
    }

    private Set<VolunteerSkill> resolveSkills(List<String> skillCodes) {
        if (skillCodes != null && !skillCodes.isEmpty()) {
            List<VolunteerSkill> found = skillRepository.findByCodeIn(skillCodes);
            if (!found.isEmpty()) {
                return new HashSet<>(found);
            }
        }
        return skillRepository.findByCodeIgnoreCase("COMMUNITY_SUPPORT")
                .map(Set::of)
                .orElseGet(HashSet::new);
    }
}
