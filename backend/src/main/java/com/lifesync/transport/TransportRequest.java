package com.lifesync.transport;

import com.lifesync.user.User;
import com.lifesync.volunteer.VolunteerProfile;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "transport_requests",
        indexes = {
                @Index(name = "idx_transport_status", columnList = "status,created_at"),
                @Index(name = "idx_transport_requester", columnList = "requester_user_id"),
                @Index(name = "idx_transport_driver", columnList = "assigned_volunteer_id")
        }
)
public class TransportRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_code", nullable = false, unique = true, length = 32)
    private String requestCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_user_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_volunteer_id")
    private VolunteerProfile assignedVolunteer;

    @Column(name = "pickup_address", nullable = false, length = 300)
    private String pickupAddress;

    @Column(name = "pickup_lat", nullable = false)
    private Double pickupLat;

    @Column(name = "pickup_lng", nullable = false)
    private Double pickupLng;

    @Column(name = "destination_address", nullable = false, length = 300)
    private String destinationAddress;

    @Column(name = "destination_lat", nullable = false)
    private Double destinationLat;

    @Column(name = "destination_lng", nullable = false)
    private Double destinationLng;

    @Enumerated(EnumType.STRING)
    @Column(name = "transport_requirement", nullable = false, length = 40)
    private TransportRequirement transportRequirement = TransportRequirement.STANDARD_CAR;

    @Column(name = "passenger_count", nullable = false)
    private int passengerCount = 1;

    @Column(name = "additional_notes", length = 1000)
    private String additionalNotes;

    @Column(name = "estimated_distance_km", nullable = false)
    private double estimatedDistanceKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransportStatus status = TransportStatus.REQUESTED;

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
    public String getRequestCode() { return requestCode; }
    public void setRequestCode(String requestCode) { this.requestCode = requestCode; }
    public User getRequester() { return requester; }
    public void setRequester(User requester) { this.requester = requester; }
    public VolunteerProfile getAssignedVolunteer() { return assignedVolunteer; }
    public void setAssignedVolunteer(VolunteerProfile assignedVolunteer) { this.assignedVolunteer = assignedVolunteer; }
    public String getPickupAddress() { return pickupAddress; }
    public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }
    public Double getPickupLat() { return pickupLat; }
    public void setPickupLat(Double pickupLat) { this.pickupLat = pickupLat; }
    public Double getPickupLng() { return pickupLng; }
    public void setPickupLng(Double pickupLng) { this.pickupLng = pickupLng; }
    public String getDestinationAddress() { return destinationAddress; }
    public void setDestinationAddress(String destinationAddress) { this.destinationAddress = destinationAddress; }
    public Double getDestinationLat() { return destinationLat; }
    public void setDestinationLat(Double destinationLat) { this.destinationLat = destinationLat; }
    public Double getDestinationLng() { return destinationLng; }
    public void setDestinationLng(Double destinationLng) { this.destinationLng = destinationLng; }
    public TransportRequirement getTransportRequirement() { return transportRequirement; }
    public void setTransportRequirement(TransportRequirement transportRequirement) { this.transportRequirement = transportRequirement; }
    public int getPassengerCount() { return passengerCount; }
    public void setPassengerCount(int passengerCount) { this.passengerCount = passengerCount; }
    public String getAdditionalNotes() { return additionalNotes; }
    public void setAdditionalNotes(String additionalNotes) { this.additionalNotes = additionalNotes; }
    public double getEstimatedDistanceKm() { return estimatedDistanceKm; }
    public void setEstimatedDistanceKm(double estimatedDistanceKm) { this.estimatedDistanceKm = estimatedDistanceKm; }
    public TransportStatus getStatus() { return status; }
    public void setStatus(TransportStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
