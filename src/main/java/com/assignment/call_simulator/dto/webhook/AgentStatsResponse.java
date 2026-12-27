package com.assignment.call_simulator.dto.webhook;


import com.fasterxml.jackson.annotation.JsonProperty;

public record AgentStatsResponse(
        int available,

        @JsonProperty("on_call")
        int onCall,

        @JsonProperty("break")
        int breakCount,

        int offline
) {
}