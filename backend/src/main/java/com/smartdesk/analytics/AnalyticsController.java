package com.smartdesk.analytics;

import com.smartdesk.analytics.AnalyticsDtos.AgentPerformance;
import com.smartdesk.analytics.AnalyticsDtos.CategoryCount;
import com.smartdesk.analytics.AnalyticsDtos.MonthlyPoint;
import com.smartdesk.analytics.AnalyticsDtos.Overview;
import com.smartdesk.analytics.AnalyticsDtos.SlaStats;
import com.smartdesk.users.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    public Overview overview(@AuthenticationPrincipal AuthUser me) {
        return analyticsService.overview(me);
    }

    @GetMapping("/by-category")
    public List<CategoryCount> byCategory(@AuthenticationPrincipal AuthUser me) {
        return analyticsService.byCategory(me);
    }

    @GetMapping("/by-agent")
    public List<AgentPerformance> byAgent(@AuthenticationPrincipal AuthUser me) {
        return analyticsService.byAgent(me);
    }

    @GetMapping("/monthly")
    public List<MonthlyPoint> monthly(@AuthenticationPrincipal AuthUser me) {
        return analyticsService.monthly(me);
    }

    @GetMapping("/sla")
    public SlaStats sla(@AuthenticationPrincipal AuthUser me) {
        return analyticsService.sla(me);
    }
}
