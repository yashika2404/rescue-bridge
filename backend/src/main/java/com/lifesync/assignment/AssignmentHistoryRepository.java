package com.lifesync.assignment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssignmentHistoryRepository extends JpaRepository<AssignmentHistory, Long> {
    List<AssignmentHistory> findByEmergencyIdOrderByCreatedAtAsc(Long emergencyId);
}
