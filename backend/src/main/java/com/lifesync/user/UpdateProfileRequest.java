package com.lifesync.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @Size(max = 30)
        String phone,

        Double latitude,
        Double longitude,

        @Size(max = 255)
        String address,

        @Size(max = 100)
        String city,

        @Size(max = 512)
        String fcmToken
) {}
