package com.smartdesk.analytics;

import java.util.UUID;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record Overview(
            long total,
            long open,
            long resolved,
            long closed,
            long cancelled,
            Double avgResolutionHours,
            long overdue,
            double aiAcceptanceRate,
            long aiAccepted,
            long aiRejected
    ) {
    }

    public record CategoryCount(String category, long count) {
    }

    public record AgentPerformance(
            UUID agentId,
            String agentName,
            long assigned,
            long resolved,
            Double avgResolutionHours,
            long overdue
    ) {
    }

    public record MonthlyPoint(String month, long created, long resolved) {
    }

    public record SlaStats(
            double complianceRate,
            long resolvedInSla,
            long resolvedLate,
            long openOverdue,
            long atRisk
    ) {
    }
}
