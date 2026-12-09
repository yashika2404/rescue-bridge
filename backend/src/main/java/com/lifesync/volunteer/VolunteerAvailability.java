package com.lifesync.volunteer;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "volunteer_availabilities",
        indexes = {
                @Index(name = "idx_vol_avail_flag", columnList = "is_available,status")
        }
)
public class VolunteerAvailability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "volunteer_profile_id", nullable = false, unique = true)
    private VolunteerProfile volunteerProfile;

    @Column(name = "is_available", nullable = false)
    private boolean available = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AvailabilityStatus status = AvailabilityStatus.AVAILABLE_NOW;

    @Column(name = "current_latitude")
    private Double currentLatitude;

    @Column(name = "current_longitude")
    private Double currentLongitude;

    @Column(name = "location_label", length = 255)
    private String locationLabel;

    @Column(name = "preferred_shift_start", length = 20)
    private String preferredShiftStart;

    @Column(name = "preferred_shift_end", length = 20)
    private String preferredShiftEnd;

    @Column(length = 255)
    private String notes;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    public void touch() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public VolunteerProfile getVolunteerProfile() { return volunteerProfile; }
    public void setVolunteerProfile(VolunteerProfile volunteerProfile) { this.volunteerProfile = volunteerProfile; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public AvailabilityStatus getStatus() { return status; }
    public void setStatus(AvailabilityStatus status) { this.status = status; }
    public Double getCurrentLatitude() { return currentLatitude; }
    public void setCurrentLatitude(Double currentLatitude) { this.currentLatitude = currentLatitude; }
    public Double getCurrentLongitude() { return currentLongitude; }
    public void setCurrentLongitude(Double currentLongitude) { this.currentLongitude = currentLongitude; }
    public String getLocationLabel() { return locationLabel; }
    public void setLocationLabel(String locationLabel) { this.locationLabel = locationLabel; }
    public String getPreferredShiftStart() { return preferredShiftStart; }
    public void setPreferredShiftStart(String preferredShiftStart) { this.preferredShiftStart = preferredShiftStart; }
    public String getPreferredShiftEnd() { return preferredShiftEnd; }
    public void setPreferredShiftEnd(String preferredShiftEnd) { this.preferredShiftEnd = preferredShiftEnd; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
