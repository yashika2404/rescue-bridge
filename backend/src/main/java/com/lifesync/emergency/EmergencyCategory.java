package com.lifesync.emergency;

import com.lifesync.volunteer.VolunteerSkill;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "emergency_categories",
        indexes = {
                @Index(name = "idx_emg_cat_code", columnList = "code", unique = true)
        }
)
public class EmergencyCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_severity", nullable = false, length = 20)
    private EmergencySeverity defaultSeverity = EmergencySeverity.HIGH;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "category_required_skills",
            joinColumns = @JoinColumn(name = "category_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<VolunteerSkill> requiredSkills = new HashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public EmergencySeverity getDefaultSeverity() { return defaultSeverity; }
    public void setDefaultSeverity(EmergencySeverity defaultSeverity) { this.defaultSeverity = defaultSeverity; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Set<VolunteerSkill> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(Set<VolunteerSkill> requiredSkills) { this.requiredSkills = requiredSkills; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
