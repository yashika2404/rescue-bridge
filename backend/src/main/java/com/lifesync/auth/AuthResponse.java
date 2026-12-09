package com.lifesync.auth;

import com.lifesync.user.UserDto;
import com.lifesync.volunteer.VerificationStatus;

public record AuthResponse(
        String token,
        String tokenType,
        UserDto user,
        VerificationStatus volunteerVerificationStatus
) {}
