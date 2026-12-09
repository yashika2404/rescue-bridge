package com.lifesync.emergency;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmergencyRepository extends JpaRepository<Emergency, Long> {
    Optional<Emergency> findByEmergencyCode(String emergencyCode);
    Page<Emergency> findByReporterIdOrderByCreatedAtDesc(Long reporterId, Pageable pageable);
    Page<Emergency> findByStatusInOrderByCreatedAtDesc(Collection<EmergencyStatus> statuses, Pageable pageable);
    Page<Emergency> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<Emergency> findByStatusNotIn(Collection<EmergencyStatus> excludedStatuses);
    long countByStatusIn(Collection<EmergencyStatus> statuses);
    long countByStatus(EmergencyStatus status);

    @Query("""
            SELECT e FROM Emergency e
            WHERE e.category.id = :categoryId
              AND e.createdAt >= :since
              AND e.status NOT IN :excludedStatuses
            """)
    List<Emergency> findRecentByCategoryAndNotStatus(
            @Param("categoryId") Long categoryId,
            @Param("since") Instant since,
            @Param("excludedStatuses") Collection<EmergencyStatus> excludedStatuses
    );

    @Query("""
            SELECT e FROM Emergency e
            WHERE (:status IS NULL OR e.status = :status)
              AND (:categoryCode IS NULL OR e.category.code = :categoryCode)
              AND (:severity IS NULL OR e.severity = :severity)
              AND (:search IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.address) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.emergencyCode) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY e.createdAt DESC
            """)
    Page<Emergency> searchEmergencies(
            @Param("status") EmergencyStatus status,
            @Param("categoryCode") String categoryCode,
            @Param("severity") EmergencySeverity severity,
            @Param("search") String search,
            Pageable pageable
    );
}
