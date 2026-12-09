package com.lifesync.emergency;

import com.lifesync.analytics.AuditService;
import com.lifesync.emergency.EmergencyDtos.CreateCategoryRequest;
import com.lifesync.emergency.EmergencyDtos.EmergencyCategoryDto;
import com.lifesync.exception.ConflictException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.VolunteerSkill;
import com.lifesync.volunteer.VolunteerSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

@Service
public class EmergencyCategoryService {

    private final EmergencyCategoryRepository categoryRepository;
    private final VolunteerSkillRepository skillRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public EmergencyCategoryService(
            EmergencyCategoryRepository categoryRepository,
            VolunteerSkillRepository skillRepository,
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.categoryRepository = categoryRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public List<EmergencyCategoryDto> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(EmergencyCategoryDto::from)
                .toList();
    }

    public List<EmergencyCategoryDto> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(EmergencyCategoryDto::from)
                .toList();
    }

    @Transactional
    public EmergencyCategoryDto createCategory(Long adminUserId, CreateCategoryRequest req) {
        String code = req.code().trim().toUpperCase().replace(' ', '_');
        if (categoryRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new ConflictException("Emergency category with code " + code + " already exists.");
        }
        EmergencyCategory category = new EmergencyCategory();
        category.setCode(code);
        category.setName(req.name().trim());
        category.setDescription(req.description());
        category.setDefaultSeverity(req.defaultSeverity());
        category.setActive(true);
        if (req.requiredSkillCodes() != null && !req.requiredSkillCodes().isEmpty()) {
            List<VolunteerSkill> skills = skillRepository.findByCodeIn(req.requiredSkillCodes());
            category.setRequiredSkills(new HashSet<>(skills));
        }
        EmergencyCategory saved = categoryRepository.save(category);
        User admin = userRepository.findById(adminUserId).orElse(null);
        auditService.log(admin, "CATEGORY_CREATED", "EMERGENCY_CATEGORY", saved.getId(),
                "Created category " + saved.getCode());
        return EmergencyCategoryDto.from(saved);
    }

    @Transactional
    public EmergencyCategoryDto toggleCategory(Long adminUserId, Long categoryId, boolean active) {
        EmergencyCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency category not found."));
        category.setActive(active);
        EmergencyCategory saved = categoryRepository.save(category);
        User admin = userRepository.findById(adminUserId).orElse(null);
        auditService.log(admin, "CATEGORY_TOGGLED", "EMERGENCY_CATEGORY", saved.getId(),
                "Set active=" + active + " for " + saved.getCode());
        return EmergencyCategoryDto.from(saved);
    }
}
