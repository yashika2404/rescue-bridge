package com.lifesync.volunteer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VolunteerSkillRepository extends JpaRepository<VolunteerSkill, Long> {
    Optional<VolunteerSkill> findByCodeIgnoreCase(String code);
    List<VolunteerSkill> findByCodeIn(List<String> codes);
}
