package com.lifesync.assignment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AssignmentDtos {

    private AssignmentDtos() {}

    public record AssignmentDto(
            Long id,
            Long emergencyId,
            String emergencyCode,
            String emergencyTitle,
            String emergencyCategory,
            String emergencySeverity,
            String emergencyAddress,
            Double emergencyLatitude,
            Double emergencyLongitude,
            Long volunteerProfileId,
            Long volunteerUserId,
            String volunteerName,
            String volunteerPhone,
            String vehicleType,
            AssignmentStatus status,
            int attemptNumber,
            double matchScore,
            double skillScore,
            double proximityScore,
            double availabilityScore,
            double reliabilityScore,
            double distanceKm,
            String matchExplanation,
            String rejectionReason,
            Instant assignedAt,
            Instant expiresAt,
            Instant respondedAt,
            Instant completedAt
    ) {
        public static AssignmentDto from(Assignment a) {
            return new AssignmentDto(
                    a.getId(),
                    a.getEmergency().getId(),
                    a.getEmergency().getEmergencyCode(),
                    a.getEmergency().getTitle(),
                    a.getEmergency().getCategory().getName(),
                    a.getEmergency().getSeverity().name(),
                    a.getEmergency().getAddress(),
                    a.getEmergency().getLatitude(),
                    a.getEmergency().getLongitude(),
                    a.getVolunteerProfile().getId(),
                    a.getVolunteerProfile().getUser().getId(),
                    a.getVolunteerProfile().getUser().getFullName(),
                    a.getVolunteerProfile().getUser().getPhone(),
                    a.getVolunteerProfile().getVehicleType(),
                    a.getStatus(),
                    a.getAttemptNumber(),
                    a.getMatchScore(),
                    a.getSkillScore(),
                    a.getProximityScore(),
                    a.getAvailabilityScore(),
                    a.getReliabilityScore(),
                    a.getDistanceKm(),
                    a.getMatchExplanation(),
                    a.getRejectionReason(),
                    a.getAssignedAt(),
                    a.getExpiresAt(),
                    a.getRespondedAt(),
                    a.getCompletedAt()
            );
        }
    }

    public record AssignmentHistoryDto(
            Long id,
            Long assignmentId,
            Long volunteerProfileId,
            String volunteerName,
            int attemptNumber,
            String action,
            double score,
            String reason,
            Instant createdAt
    ) {
        public static AssignmentHistoryDto from(AssignmentHistory h) {
            return new AssignmentHistoryDto(
                    h.getId(),
                    h.getAssignment() != null ? h.getAssignment().getId() : null,
                    h.getVolunteerProfile().getId(),
                    h.getVolunteerProfile().getUser().getFullName(),
                    h.getAttemptNumber(),
                    h.getAction(),
                    h.getScore(),
                    h.getReason(),
                    h.getCreatedAt()
            );
        }
    }

    public record RejectAssignmentRequest(@Size(max = 500) String reason) {}

    public record UpdateAssignmentStatusRequest(
            @NotNull AssignmentStatus status,
            @Size(max = 500) String notes
    ) {}
}
