package com.lifesync.user;

import java.time.Instant;

public record UserDto(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        AccountStatus accountStatus,
        Double latitude,
        Double longitude,
        String address,
        String city,
        Instant createdAt
) {
    public static UserDto from(User u) {
        return new UserDto(
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                u.getPhone(),
                u.getRole(),
                u.getAccountStatus(),
                u.getLatitude(),
                u.getLongitude(),
                u.getAddress(),
                u.getCity(),
                u.getCreatedAt()
        );
    }
}
