package com.lifesync.emergency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmergencyCategoryRepository extends JpaRepository<EmergencyCategory, Long> {
    Optional<EmergencyCategory> findByCodeIgnoreCase(String code);
    List<EmergencyCategory> findByActiveTrueOrderByNameAsc();
}
