package com.lifesync.blooddonor;

import com.lifesync.emergency.EmergencySeverity;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;

public final class BloodDonorDtos {

    public static final String MEDICAL_DISCLAIMER =
            "Medical Disclaimer: Interval checks are informational only. Final blood donation eligibility must be confirmed by a qualified medical professional or licensed blood bank.";

    private BloodDonorDtos() {}

    public record RegisterDonorRequest(
            @NotBlank(message = "Blood group is required")
            String bloodGroup,

            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
            Double latitude,

            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
            Double longitude,

            @NotBlank @Size(max = 255)
            String address,

            @Size(max = 100)
            String city,

            boolean available,
            boolean contactConsent,
            LocalDate lastDonationDate,

            @AssertTrue(message = "You must acknowledge the medical eligibility disclaimer")
            boolean disclaimerAcknowledged
    ) {}

    public record DonorSearchResultDto(
            Long donorProfileId,
            String displayName,
            String bloodGroup,
            String city,
            String approximateArea,
            Double latitude,
            Double longitude,
            double distanceKm,
            boolean available,
            boolean contactConsent,
            LocalDate lastDonationDate,
            boolean intervalCheckPassed,
            long daysSinceLastDonation,
            String eligibilityNote,
            String disclaimer
    ) {}

    public record CreateBloodRequestDto(
            Long donorProfileId,
            @NotBlank String bloodGroup,
            @Min(1) @Max(10) int unitsNeeded,
            EmergencySeverity urgency,
            @NotBlank @Size(max = 200) String hospitalName,
            @NotBlank @Size(max = 300) String address,
            @NotNull Double latitude,
            @NotNull Double longitude,
            @Size(max = 1000) String notes
    ) {}

    public record BloodRequestResponseDto(
            Long id,
            Long requesterId,
            String requesterName,
            Long donorProfileId,
            String donorName,
            String donorPhoneDisclosed,
            String donorEmailDisclosed,
            String bloodGroup,
            int unitsNeeded,
            EmergencySeverity urgency,
            String hospitalName,
            String address,
            Double latitude,
            Double longitude,
            String notes,
            BloodRequestStatus status,
            boolean contactDisclosed,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
