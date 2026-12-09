package com.lifesync.volunteer;

import com.lifesync.user.AccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VolunteerProfileRepository extends JpaRepository<VolunteerProfile, Long> {
    Optional<VolunteerProfile> findByUserId(Long userId);
    Page<VolunteerProfile> findByVerificationStatus(VerificationStatus status, Pageable pageable);
    long countByVerificationStatus(VerificationStatus status);

    @Query("""
            SELECT vp FROM VolunteerProfile vp
            JOIN FETCH vp.user u
            LEFT JOIN FETCH vp.availability a
            WHERE vp.verificationStatus = :verificationStatus
              AND u.accountStatus = :accountStatus
            """)
    List<VolunteerProfile> findEligibleCandidates(
            @Param("verificationStatus") VerificationStatus verificationStatus,
            @Param("accountStatus") AccountStatus accountStatus
    );

    @Query("""
            SELECT COUNT(vp) FROM VolunteerProfile vp
            JOIN vp.availability a
            WHERE vp.verificationStatus = 'VERIFIED'
              AND vp.user.accountStatus = 'ACTIVE'
              AND a.available = true
            """)
    long countVerifiedAndAvailable();
}
