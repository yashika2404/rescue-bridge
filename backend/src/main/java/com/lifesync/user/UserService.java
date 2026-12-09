package com.lifesync.user;

import com.lifesync.analytics.AuditService;
import com.lifesync.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AuditService auditService;

    public UserService(UserRepository userRepository, AuditService auditService) {
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public User getEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    public UserDto getProfile(Long userId) {
        return UserDto.from(getEntityById(userId));
    }

    @Transactional
    public UserDto updateProfile(Long userId, UpdateProfileRequest req) {
        User user = getEntityById(userId);
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone());
        if (req.latitude() != null) user.setLatitude(req.latitude());
        if (req.longitude() != null) user.setLongitude(req.longitude());
        if (req.address() != null) user.setAddress(req.address());
        if (req.city() != null) user.setCity(req.city());
        if (req.fcmToken() != null) user.setFcmToken(req.fcmToken());
        User saved = userRepository.save(user);
        auditService.log(saved, "PROFILE_UPDATED", "USER", saved.getId(), "User updated personal profile");
        return UserDto.from(saved);
    }
}
