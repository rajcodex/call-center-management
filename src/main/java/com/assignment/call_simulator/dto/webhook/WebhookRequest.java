package com.assignment.call_simulator.dto.webhook;


import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.JsonNode;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookRequest {

    @JsonProperty("event_id")
    private String eventId;

    @JsonProperty("run_id")
    private String runId;

    private String type;

    @JsonProperty("occurred_at")
    private Instant occurredAt;

    @JsonProperty("call_id")
    private String callId;

    @JsonProperty("agent_id")
    private String agentId;

    private JsonNode data;

    public String getEventId() {
        return eventId;
    }

    public String getRunId() {
        return runId;
    }

    public String getType() {
        return type;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getCallId() {
        return callId;
    }

    public String getAgentId() {
        return agentId;
    }

    public JsonNode getData() {
        return data;
    }
}