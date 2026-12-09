package com.lifesync.transport;

import jakarta.validation.constraints.*;

import java.time.Instant;

public final class TransportDtos {

    public static final String TRANSPORT_DISCLAIMER =
            "Community Transport Notice: Rescue Bridge coordinates volunteer community rides for urgent mobility needs. It is NOT an emergency ambulance service. For critical medical transport, call 112/911.";

    private TransportDtos() {}

    public record CreateTransportRequest(
            @NotBlank @Size(max = 300) String pickupAddress,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double pickupLat,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double pickupLng,
            @NotBlank @Size(max = 300) String destinationAddress,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double destinationLat,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double destinationLng,
            @NotNull TransportRequirement transportRequirement,
            @Min(1) @Max(8) int passengerCount,
            @Size(max = 1000) String additionalNotes
    ) {}

    public record VolunteerDriverDto(
            Long volunteerProfileId,
            String driverName,
            String vehicleType,
            String vehiclePlate,
            double distanceToPickupKm,
            double reliabilityScore
    ) {}

    public record TransportRequestDto(
            Long id,
            String requestCode,
            Long requesterId,
            String requesterName,
            Long assignedVolunteerId,
            String assignedDriverName,
            String assignedDriverPhone,
            String vehicleType,
            String vehiclePlate,
            String pickupAddress,
            Double pickupLat,
            Double pickupLng,
            String destinationAddress,
            Double destinationLat,
            Double destinationLng,
            TransportRequirement transportRequirement,
            int passengerCount,
            String additionalNotes,
            double estimatedDistanceKm,
            TransportStatus status,
            String disclaimer,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static TransportRequestDto from(TransportRequest tr) {
            return new TransportRequestDto(
                    tr.getId(),
                    tr.getRequestCode(),
                    tr.getRequester().getId(),
                    tr.getRequester().getFullName(),
                    tr.getAssignedVolunteer() != null ? tr.getAssignedVolunteer().getId() : null,
                    tr.getAssignedVolunteer() != null ? tr.getAssignedVolunteer().getUser().getFullName() : null,
                    tr.getAssignedVolunteer() != null ? tr.getAssignedVolunteer().getUser().getPhone() : null,
                    tr.getAssignedVolunteer() != null ? tr.getAssignedVolunteer().getVehicleType() : null,
                    tr.getAssignedVolunteer() != null ? tr.getAssignedVolunteer().getVehiclePlate() : null,
                    tr.getPickupAddress(),
                    tr.getPickupLat(),
                    tr.getPickupLng(),
                    tr.getDestinationAddress(),
                    tr.getDestinationLat(),
                    tr.getDestinationLng(),
                    tr.getTransportRequirement(),
                    tr.getPassengerCount(),
                    tr.getAdditionalNotes(),
                    tr.getEstimatedDistanceKm(),
                    tr.getStatus(),
                    TRANSPORT_DISCLAIMER,
                    tr.getCreatedAt(),
                    tr.getUpdatedAt()
            );
        }
    }
}
