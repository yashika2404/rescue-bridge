package com.lifesync.emergency;

import com.lifesync.assignment.AssignmentDtos.AssignmentDto;
import com.lifesync.assignment.AssignmentDtos.AssignmentHistoryDto;
import com.lifesync.volunteer.VolunteerDtos.SkillDto;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public final class EmergencyDtos {

    private EmergencyDtos() {}

    public record EmergencyCategoryDto(
            Long id,
            String code,
            String name,
            String description,
            EmergencySeverity defaultSeverity,
            boolean active,
            List<SkillDto> requiredSkills
    ) {
        public static EmergencyCategoryDto from(EmergencyCategory c) {
            return new EmergencyCategoryDto(
                    c.getId(),
                    c.getCode(),
                    c.getName(),
                    c.getDescription(),
                    c.getDefaultSeverity(),
                    c.isActive(),
                    c.getRequiredSkills().stream().map(SkillDto::from).toList()
            );
        }
    }

    public record CreateCategoryRequest(
            @NotBlank @Size(max = 60) String code,
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @NotNull EmergencySeverity defaultSeverity,
            List<String> requiredSkillCodes
    ) {}

    public record CreateEmergencyRequest(
            @NotBlank(message = "Emergency category is required")
            String categoryCode,

            @NotBlank(message = "Title is required")
            @Size(min = 5, max = 200)
            String title,

            @NotBlank(message = "Description is required")
            @Size(min = 10, max = 4000)
            String description,

            EmergencySeverity severity,

            @NotNull(message = "Latitude is required")
            @DecimalMin("-90.0") @DecimalMax("90.0")
            Double latitude,

            @NotNull(message = "Longitude is required")
            @DecimalMin("-180.0") @DecimalMax("180.0")
            Double longitude,

            @NotBlank(message = "Address is required")
            @Size(max = 300)
            String address,

            @Size(max = 100)
            String area,

            String imageUrl
    ) {}

    public record EmergencyDto(
            Long id,
            String emergencyCode,
            Long reporterId,
            String reporterName,
            String categoryCode,
            String categoryName,
            String title,
            String description,
            EmergencySeverity severity,
            Double latitude,
            Double longitude,
            String address,
            String area,
            String imageUrl,
            EmergencyStatus status,
            Long possibleDuplicateOfId,
            String aiSummary,
            Instant assignedAt,
            Instant acceptedAt,
            Instant resolvedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static EmergencyDto from(Emergency e) {
            return new EmergencyDto(
                    e.getId(),
                    e.getEmergencyCode(),
                    e.getReporter().getId(),
                    e.getReporter().getFullName(),
                    e.getCategory().getCode(),
                    e.getCategory().getName(),
                    e.getTitle(),
                    e.getDescription(),
                    e.getSeverity(),
                    e.getLatitude(),
                    e.getLongitude(),
                    e.getAddress(),
                    e.getArea(),
                    e.getImageUrl(),
                    e.getStatus(),
                    e.getPossibleDuplicateOfId(),
                    e.getAiSummary(),
                    e.getAssignedAt(),
                    e.getAcceptedAt(),
                    e.getResolvedAt(),
                    e.getCreatedAt(),
                    e.getUpdatedAt()
            );
        }
    }

    public record NearbyEmergencyPinDto(
            Long id,
            String emergencyCode,
            String categoryCode,
            String categoryName,
            String title,
            EmergencySeverity severity,
            EmergencyStatus status,
            Double latitude,
            Double longitude,
            String area,
            Instant createdAt
    ) {
        public static NearbyEmergencyPinDto from(Emergency e) {
            return new NearbyEmergencyPinDto(
                    e.getId(),
                    e.getEmergencyCode(),
                    e.getCategory().getCode(),
                    e.getCategory().getName(),
                    e.getTitle(),
                    e.getSeverity(),
                    e.getStatus(),
                    e.getLatitude(),
                    e.getLongitude(),
                    e.getArea(),
                    e.getCreatedAt()
            );
        }
    }

    public record EmergencyLogDto(
            Long id,
            String actorName,
            String eventType,
            EmergencyStatus previousStatus,
            EmergencyStatus newStatus,
            String details,
            Instant createdAt
    ) {
        public static EmergencyLogDto from(EmergencyLog l) {
            return new EmergencyLogDto(
                    l.getId(),
                    l.getActorUser() != null ? l.getActorUser().getFullName() : "Rescue Bridge System",
                    l.getEventType(),
                    l.getPreviousStatus(),
                    l.getNewStatus(),
                    l.getDetails(),
                    l.getCreatedAt()
            );
        }
    }

    public record EmergencyDetailDto(
            EmergencyDto emergency,
            AssignmentDto activeAssignment,
            List<AssignmentDto> assignments,
            List<AssignmentHistoryDto> assignmentHistory,
            List<EmergencyLogDto> logs
    ) {}

    public record DuplicateCandidateDto(
            Long id,
            String emergencyCode,
            String title,
            EmergencyStatus status,
            double distanceMeters,
            Instant createdAt
    ) {}

    public record UpdateEmergencyStatusRequest(
            @NotNull EmergencyStatus status,
            @Size(max = 500) String reason
    ) {}

    public record ManualAssignRequest(
            @NotNull(message = "Volunteer profile ID is required") Long volunteerProfileId,
            @Size(max = 500) String reason
    ) {}

    public record AdminCandidateVolunteerDto(
            Long volunteerProfileId,
            String fullName,
            String email,
            String phone,
            String city,
            String availabilityStatus,
            boolean available,
            double serviceRadiusKm,
            double distanceKm,
            boolean withinRadius,
            int activeAssignments,
            double reliabilityScore,
            List<String> skills,
            boolean alreadyAttempted
    ) {}
}
