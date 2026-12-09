package com.lifesync.volunteer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VolunteerAvailabilityRepository extends JpaRepository<VolunteerAvailability, Long> {
    Optional<VolunteerAvailability> findByVolunteerProfileId(Long volunteerProfileId);
}
