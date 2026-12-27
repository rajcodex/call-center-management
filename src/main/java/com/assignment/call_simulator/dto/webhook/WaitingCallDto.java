package com.assignment.call_simulator.dto.webhook;


import java.time.Instant;

public record WaitingCallDto(
        String callId,
        String callerNumber,
        String queueName,
        String agentId,
        Instant queuedAt,
        long waitedSeconds
) {
}
