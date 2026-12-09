package com.lifesync.feedback;

import com.lifesync.emergency.Emergency;
import com.lifesync.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "feedbacks",
        indexes = {
                @Index(name = "idx_feedback_emergency", columnList = "emergency_id"),
                @Index(name = "idx_feedback_volunteer", columnList = "volunteer_user_id")
        }
)
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "emergency_id", nullable = false)
    private Emergency emergency;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submitted_by_user_id", nullable = false)
    private User submittedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "volunteer_user_id")
    private User volunteerUser;

    @Column(nullable = false)
    private int rating;

    @Column(length = 1000)
    private String comment;

    @Column(name = "response_helpful", nullable = false)
    private boolean responseHelpful = true;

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
    public User getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(User submittedBy) { this.submittedBy = submittedBy; }
    public User getVolunteerUser() { return volunteerUser; }
    public void setVolunteerUser(User volunteerUser) { this.volunteerUser = volunteerUser; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public boolean isResponseHelpful() { return responseHelpful; }
    public void setResponseHelpful(boolean responseHelpful) { this.responseHelpful = responseHelpful; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
