package com.lifesync.volunteer;

import com.lifesync.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "volunteer_profiles",
        indexes = {
                @Index(name = "idx_volunteer_verification", columnList = "verification_status"),
                @Index(name = "idx_volunteer_user", columnList = "user_id", unique = true)
        }
)
public class VolunteerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "verification_notes", length = 500)
    private String verificationNotes;

    @Column(name = "verified_by_user_id")
    private Long verifiedByUserId;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "government_id_ref", length = 120)
    private String governmentIdRef;

    @Column(name = "certification_summary", length = 500)
    private String certificationSummary;

    @Column(name = "vehicle_type", length = 60)
    private String vehicleType;

    @Column(name = "vehicle_plate", length = 40)
    private String vehiclePlate;

    @Column(name = "service_radius_km", nullable = false)
    private double serviceRadiusKm = 15.0;

    @Column(name = "reliability_score", nullable = false)
    private double reliabilityScore = 75.0;

    @Column(name = "total_assigned", nullable = false)
    private int totalAssigned = 0;

    @Column(name = "total_accepted", nullable = false)
    private int totalAccepted = 0;

    @Column(name = "total_rejected", nullable = false)
    private int totalRejected = 0;

    @Column(name = "total_timed_out", nullable = false)
    private int totalTimedOut = 0;

    @Column(name = "total_completed", nullable = false)
    private int totalCompleted = 0;

    @Column(name = "average_rating", nullable = false)
    private double averageRating = 0.0;

    @Column(name = "rating_count", nullable = false)
    private int ratingCount = 0;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "volunteer_profile_skills",
            joinColumns = @JoinColumn(name = "volunteer_profile_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<VolunteerSkill> skills = new HashSet<>();

    @OneToOne(mappedBy = "volunteerProfile", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private VolunteerAvailability availability;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getVerificationNotes() { return verificationNotes; }
    public void setVerificationNotes(String verificationNotes) { this.verificationNotes = verificationNotes; }
    public Long getVerifiedByUserId() { return verifiedByUserId; }
    public void setVerifiedByUserId(Long verifiedByUserId) { this.verifiedByUserId = verifiedByUserId; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
    public String getGovernmentIdRef() { return governmentIdRef; }
    public void setGovernmentIdRef(String governmentIdRef) { this.governmentIdRef = governmentIdRef; }
    public String getCertificationSummary() { return certificationSummary; }
    public void setCertificationSummary(String certificationSummary) { this.certificationSummary = certificationSummary; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }
    public double getServiceRadiusKm() { return serviceRadiusKm; }
    public void setServiceRadiusKm(double serviceRadiusKm) { this.serviceRadiusKm = serviceRadiusKm; }
    public double getReliabilityScore() { return reliabilityScore; }
    public void setReliabilityScore(double reliabilityScore) { this.reliabilityScore = reliabilityScore; }
    public int getTotalAssigned() { return totalAssigned; }
    public void setTotalAssigned(int totalAssigned) { this.totalAssigned = totalAssigned; }
    public int getTotalAccepted() { return totalAccepted; }
    public void setTotalAccepted(int totalAccepted) { this.totalAccepted = totalAccepted; }
    public int getTotalRejected() { return totalRejected; }
    public void setTotalRejected(int totalRejected) { this.totalRejected = totalRejected; }
    public int getTotalTimedOut() { return totalTimedOut; }
    public void setTotalTimedOut(int totalTimedOut) { this.totalTimedOut = totalTimedOut; }
    public int getTotalCompleted() { return totalCompleted; }
    public void setTotalCompleted(int totalCompleted) { this.totalCompleted = totalCompleted; }
    public double getAverageRating() { return averageRating; }
    public void setAverageRating(double averageRating) { this.averageRating = averageRating; }
    public int getRatingCount() { return ratingCount; }
    public void setRatingCount(int ratingCount) { this.ratingCount = ratingCount; }
    public Set<VolunteerSkill> getSkills() { return skills; }
    public void setSkills(Set<VolunteerSkill> skills) { this.skills = skills; }
    public VolunteerAvailability getAvailability() { return availability; }
    public void setAvailability(VolunteerAvailability availability) { this.availability = availability; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
