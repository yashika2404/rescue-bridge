package com.lifesync.feedback;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByEmergencyIdOrderByCreatedAtDesc(Long emergencyId);
    boolean existsByEmergencyIdAndSubmittedById(Long emergencyId, Long submittedById);
    List<Feedback> findByVolunteerUserIdOrderByCreatedAtDesc(Long volunteerUserId);
}
