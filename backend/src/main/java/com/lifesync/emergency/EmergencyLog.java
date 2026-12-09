package com.lifesync.emergency;

import com.lifesync.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "emergency_logs",
        indexes = {
                @Index(name = "idx_emg_log_emergency", columnList = "emergency_id,created_at")
        }
)
public class EmergencyLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "emergency_id", nullable = false)
    private Emergency emergency;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_user_id")
    private User actorUser;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private EmergencyStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 30)
    private EmergencyStatus newStatus;

    @Column(nullable = false, length = 1000)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Emergency getEmergency() { return emergency; }
    public void setEmergency(Emergency emergency) { this.emergency = emergency; }
    public User getActorUser() { return actorUser; }
    public void setActorUser(User actorUser) { this.actorUser = actorUser; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public EmergencyStatus getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(EmergencyStatus previousStatus) { this.previousStatus = previousStatus; }
    public EmergencyStatus getNewStatus() { return newStatus; }
    public void setNewStatus(EmergencyStatus newStatus) { this.newStatus = newStatus; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
