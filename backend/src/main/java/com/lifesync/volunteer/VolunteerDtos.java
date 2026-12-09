package com.lifesync.volunteer;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class VolunteerDtos {

    private VolunteerDtos() {}

    public record SkillDto(Long id, String code, String name, String description) {
        public static SkillDto from(VolunteerSkill s) {
            return new SkillDto(s.getId(), s.getCode(), s.getName(), s.getDescription());
        }
    }

    public record AvailabilityDto(
            boolean available,
            AvailabilityStatus status,
            Double currentLatitude,
            Double currentLongitude,
            String locationLabel,
            String preferredShiftStart,
            String preferredShiftEnd,
            String notes,
            Instant updatedAt
    ) {
        public static AvailabilityDto from(VolunteerAvailability a) {
            if (a == null) return null;
            return new AvailabilityDto(
                    a.isAvailable(),
                    a.getStatus(),
                    a.getCurrentLatitude(),
                    a.getCurrentLongitude(),
                    a.getLocationLabel(),
                    a.getPreferredShiftStart(),
                    a.getPreferredShiftEnd(),
                    a.getNotes(),
                    a.getUpdatedAt()
            );
        }
    }

    public record VolunteerProfileDto(
            Long id,
            Long userId,
            String fullName,
            String email,
            String phone,
            String city,
            String address,
            VerificationStatus verificationStatus,
            String verificationNotes,
            Instant verifiedAt,
            String governmentIdRef,
            String certificationSummary,
            String vehicleType,
            String vehiclePlate,
            double serviceRadiusKm,
            double reliabilityScore,
            int totalAssigned,
            int totalAccepted,
            int totalRejected,
            int totalTimedOut,
            int totalCompleted,
            double acceptanceRate,
            double completionRate,
            double averageRating,
            int ratingCount,
            List<SkillDto> skills,
            AvailabilityDto availability
    ) {
        public static VolunteerProfileDto from(VolunteerProfile p) {
            double acceptRate = p.getTotalAssigned() > 0
                    ? Math.round((p.getTotalAccepted() * 1000.0) / p.getTotalAssigned()) / 10.0 : 0.0;
            double completeRate = p.getTotalAccepted() > 0
                    ? Math.round((p.getTotalCompleted() * 1000.0) / p.getTotalAccepted()) / 10.0 : 0.0;
            return new VolunteerProfileDto(
                    p.getId(),
                    p.getUser().getId(),
                    p.getUser().getFullName(),
                    p.getUser().getEmail(),
                    p.getUser().getPhone(),
                    p.getUser().getCity(),
                    p.getUser().getAddress(),
                    p.getVerificationStatus(),
                    p.getVerificationNotes(),
                    p.getVerifiedAt(),
                    p.getGovernmentIdRef(),
                    p.getCertificationSummary(),
                    p.getVehicleType(),
                    p.getVehiclePlate(),
                    p.getServiceRadiusKm(),
                    Math.round(p.getReliabilityScore() * 10.0) / 10.0,
                    p.getTotalAssigned(),
                    p.getTotalAccepted(),
                    p.getTotalRejected(),
                    p.getTotalTimedOut(),
                    p.getTotalCompleted(),
                    acceptRate,
                    completeRate,
                    Math.round(p.getAverageRating() * 10.0) / 10.0,
                    p.getRatingCount(),
                    p.getSkills().stream().map(SkillDto::from).toList(),
                    AvailabilityDto.from(p.getAvailability())
            );
        }
    }

    public record UpdateVolunteerProfileRequest(
            @NotNull @DecimalMin("1.0") @DecimalMax("150.0") Double serviceRadiusKm,
            @Size(max = 500) String certificationSummary,
            @Size(max = 120) String governmentIdRef,
            @Size(max = 60) String vehicleType,
            @Size(max = 40) String vehiclePlate,
            List<String> skillCodes
    ) {}

    public record UpdateAvailabilityRequest(
            @NotNull Boolean available,
            @NotNull AvailabilityStatus status,
            Double currentLatitude,
            Double currentLongitude,
            @Size(max = 255) String locationLabel,
            @Size(max = 20) String preferredShiftStart,
            @Size(max = 20) String preferredShiftEnd,
            @Size(max = 255) String notes
    ) {}

    public record VerifyVolunteerRequest(
            @NotNull VerificationStatus status,
            @Size(max = 500) String notes
    ) {}
}
