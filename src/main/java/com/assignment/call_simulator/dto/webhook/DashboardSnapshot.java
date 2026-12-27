package com.assignment.call_simulator.dto.webhook;


import java.time.Instant;
import java.util.List;

import com.assignment.call_simulator.dto.webhook.StatsResponse;

public record DashboardSnapshot(
        StatsResponse stats,
        List<WaitingCallDto> waitingCalls,
        List<AgentDto> agents,
        List<RecentCallDto> recentCalls,
        Instant currentEventTime
) {
}
