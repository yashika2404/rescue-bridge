package com.lifesync.assignment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class ReassignmentScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReassignmentScheduler.class);

    private final AssignmentRepository assignmentRepository;
    private final AssignmentService assignmentService;

    public ReassignmentScheduler(AssignmentRepository assignmentRepository, AssignmentService assignmentService) {
        this.assignmentRepository = assignmentRepository;
        this.assignmentService = assignmentService;
    }

    @Scheduled(fixedDelayString = "${lifesync.matching.reassignment-check-ms:15000}")
    public void processTimedOutAssignments() {
        List<Assignment> expired = assignmentRepository.findByStatusAndExpiresAtBefore(
                AssignmentStatus.PENDING, Instant.now());
        for (Assignment assignment : expired) {
            try {
                assignmentService.handleTimedOutAssignment(assignment.getId());
            } catch (Exception ex) {
                log.error("Error reassigning timed-out assignment {}: {}", assignment.getId(), ex.getMessage());
            }
        }
    }
}
