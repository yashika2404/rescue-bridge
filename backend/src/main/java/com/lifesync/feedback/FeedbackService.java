package com.lifesync.feedback;

import com.lifesync.assignment.Assignment;
import com.lifesync.assignment.AssignmentRepository;
import com.lifesync.assignment.AssignmentStatus;
import com.lifesync.emergency.Emergency;
import com.lifesync.emergency.EmergencyRepository;
import com.lifesync.exception.BadRequestException;
import com.lifesync.exception.ConflictException;
import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.volunteer.VolunteerProfile;
import com.lifesync.volunteer.VolunteerProfileRepository;
import com.lifesync.volunteer.VolunteerService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class FeedbackService {

    public record SubmitFeedbackRequest(
            @NotNull Long emergencyId,
            @Min(1) @Max(5) int rating,
            @Size(max = 1000) String comment,
            boolean responseHelpful
    ) {}

    public record FeedbackDto(
            Long id,
            Long emergencyId,
            String submittedByName,
            String volunteerName,
            int rating,
            String comment,
            boolean responseHelpful,
            Instant createdAt
    ) {
        public static FeedbackDto from(Feedback f) {
            return new FeedbackDto(
                    f.getId(),
                    f.getEmergency().getId(),
                    f.getSubmittedBy().getFullName(),
                    f.getVolunteerUser() != null ? f.getVolunteerUser().getFullName() : null,
                    f.getRating(),
                    f.getComment(),
                    f.isResponseHelpful(),
                    f.getCreatedAt()
            );
        }
    }

    private final FeedbackRepository feedbackRepository;
    private final EmergencyRepository emergencyRepository;
    private final AssignmentRepository assignmentRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final VolunteerService volunteerService;
    private final UserRepository userRepository;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            EmergencyRepository emergencyRepository,
            AssignmentRepository assignmentRepository,
            VolunteerProfileRepository volunteerProfileRepository,
            VolunteerService volunteerService,
            UserRepository userRepository
    ) {
        this.feedbackRepository = feedbackRepository;
        this.emergencyRepository = emergencyRepository;
        this.assignmentRepository = assignmentRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.volunteerService = volunteerService;
        this.userRepository = userRepository;
    }

    @Transactional
    public FeedbackDto submitFeedback(Long userId, SubmitFeedbackRequest req) {
        Emergency emergency = emergencyRepository.findById(req.emergencyId())
                .orElseThrow(() -> new ResourceNotFoundException("Emergency not found."));
        if (!emergency.getReporter().getId().equals(userId)) {
            throw new BadRequestException("Only the citizen who reported this emergency can submit feedback.");
        }
        if (feedbackRepository.existsByEmergencyIdAndSubmittedById(req.emergencyId(), userId)) {
            throw new ConflictException("Feedback has already been submitted for this emergency.");
        }

        User user = userRepository.findById(userId).orElseThrow();
        Assignment completedAssignment = assignmentRepository.findByEmergencyIdOrderByAttemptNumberDesc(emergency.getId())
                .stream()
                .filter(a -> a.getStatus() == AssignmentStatus.COMPLETED || a.getStatus() == AssignmentStatus.ACCEPTED
                        || a.getStatus() == AssignmentStatus.IN_PROGRESS)
                .findFirst()
                .orElse(null);

        Feedback feedback = new Feedback();
        feedback.setEmergency(emergency);
        feedback.setSubmittedBy(user);
        feedback.setRating(req.rating());
        feedback.setComment(req.comment());
        feedback.setResponseHelpful(req.responseHelpful());

        if (completedAssignment != null) {
            VolunteerProfile vp = completedAssignment.getVolunteerProfile();
            feedback.setVolunteerUser(vp.getUser());
            int count = vp.getRatingCount();
            double total = vp.getAverageRating() * count + req.rating();
            vp.setRatingCount(count + 1);
            vp.setAverageRating(Math.round((total / (count + 1)) * 100.0) / 100.0);
            volunteerProfileRepository.save(vp);
            volunteerService.recalculateReliability(vp);
        }

        return FeedbackDto.from(feedbackRepository.save(feedback));
    }

    public List<FeedbackDto> getForEmergency(Long emergencyId) {
        return feedbackRepository.findByEmergencyIdOrderByCreatedAtDesc(emergencyId).stream()
                .map(FeedbackDto::from)
                .toList();
    }
}
