package com.lifesync.analytics;

import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {}

    public record NameCountDto(String name, long count) {}

    public record MonthlyTrendDto(String month, long total, long resolved) {}

    public record HeatmapPointDto(
            Long emergencyId,
            String emergencyCode,
            String categoryName,
            String severity,
            String status,
            double latitude,
            double longitude,
            String area
    ) {}

    public record AdminDashboardMetricsDto(
            long totalCitizens,
            long totalVolunteers,
            long verifiedVolunteers,
            long availableVerifiedVolunteers,
            long pendingVolunteerVerifications,
            long activeEmergencies,
            long resolvedEmergencies,
            long totalEmergencies,
            double averageResponseMinutes,
            double volunteerAcceptanceRate,
            double volunteerCompletionRate,
            List<NameCountDto> categoryDistribution,
            List<NameCountDto> areaDistribution,
            List<NameCountDto> availabilityBreakdown,
            List<NameCountDto> topReportedLocations,
            List<MonthlyTrendDto> monthlyTrends,
            List<HeatmapPointDto> heatmapPoints
    ) {}
}
