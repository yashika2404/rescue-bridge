package com.lifesync.blooddonor;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
    List<BloodRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);
    List<BloodRequest> findByDonorProfileIdOrderByCreatedAtDesc(Long donorProfileId);
    List<BloodRequest> findAllByOrderByCreatedAtDesc();
}
