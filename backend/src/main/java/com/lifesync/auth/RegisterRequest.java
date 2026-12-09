package com.lifesync.auth;

import com.lifesync.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        String password,

        @Size(max = 30)
        String phone,

        @NotNull(message = "Role is required (CITIZEN or VOLUNTEER)")
        Role role,

        Double latitude,
        Double longitude,
        String address,
        String city,

        // Optional volunteer onboarding fields
        Double serviceRadiusKm,
        String certificationSummary,
        String governmentIdRef,
        String vehicleType,
        String vehiclePlate,
        List<String> skillCodes
) {}
