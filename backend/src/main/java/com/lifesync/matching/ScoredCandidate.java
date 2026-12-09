package com.lifesync.matching;

import com.lifesync.volunteer.VolunteerProfile;

import java.util.List;

public record ScoredCandidate(
        VolunteerProfile volunteerProfile,
        double matchScore,
        double skillScore,
        double proximityScore,
        double availabilityScore,
        double reliabilityScore,
        double distanceKm,
        int activeAssignments,
        List<String> matchedSkills,
        String explanation
) {}
