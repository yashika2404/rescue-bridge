package com.lifesync.assignment;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Assignment a WHERE a.id = :id")
    Optional<Assignment> findByIdForUpdate(@Param("id") Long id);

    List<Assignment> findByEmergencyIdOrderByAttemptNumberDesc(Long emergencyId);

    Optional<Assignment> findFirstByEmergencyIdAndStatusInOrderByAttemptNumberDesc(
            Long emergencyId, Collection<AssignmentStatus> statuses);

    List<Assignment> findByVolunteerProfileIdAndStatusInOrderByAssignedAtDesc(
            Long volunteerProfileId, Collection<AssignmentStatus> statuses);

    List<Assignment> findByVolunteerProfileIdOrderByAssignedAtDesc(Long volunteerProfileId);

    long countByVolunteerProfileIdAndStatusIn(Long volunteerProfileId, Collection<AssignmentStatus> statuses);

    boolean existsByEmergencyIdAndVolunteerProfileId(Long emergencyId, Long volunteerProfileId);

    @Query("SELECT a.volunteerProfile.id FROM Assignment a WHERE a.emergency.id = :emergencyId")
    List<Long> findAttemptedVolunteerIdsByEmergencyId(@Param("emergencyId") Long emergencyId);

    List<Assignment> findByStatusAndExpiresAtBefore(AssignmentStatus status, Instant cutoff);

    Page<Assignment> findAllByOrderByAssignedAtDesc(Pageable pageable);
}
