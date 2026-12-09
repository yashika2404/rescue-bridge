package com.lifesync.blooddonor;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BloodDonorProfileRepository extends JpaRepository<BloodDonorProfile, Long> {
    Optional<BloodDonorProfile> findByUserId(Long userId);
    List<BloodDonorProfile> findByAvailableTrue();
    List<BloodDonorProfile> findByBloodGroupAndAvailableTrue(BloodGroup bloodGroup);
}
