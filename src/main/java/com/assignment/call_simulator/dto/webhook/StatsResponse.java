package com.assignment.call_simulator.dto.webhook;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record StatsResponse(

        @JsonProperty("total_calls")
        int totalCalls,

        int answered,

        int abandoned,

        @JsonProperty("in_progress")
        int inProgress,

        int waiting,

        @JsonProperty("avg_wait_seconds")
        BigDecimal avgWaitSeconds,

        @JsonProperty("sla_percent")
        BigDecimal slaPercent,

        AgentStatsResponse agents

) {
}
