package com.lifesync.transport;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransportRequestRepository extends JpaRepository<TransportRequest, Long> {
    List<TransportRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);
    List<TransportRequest> findByAssignedVolunteerIdOrderByCreatedAtDesc(Long volunteerProfileId);
    List<TransportRequest> findByStatusOrderByCreatedAtDesc(TransportStatus status);
    List<TransportRequest> findAllByOrderByCreatedAtDesc();
}
