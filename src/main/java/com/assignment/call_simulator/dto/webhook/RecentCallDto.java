package com.assignment.call_simulator.dto.webhook;



import java.time.Instant;

public record RecentCallDto(
        String callId,
        String callerNumber,
        String queueName,
        String agentId,
        String outcome,
        Instant lastUpdatedAt
) {
}
