package com.assignment.call_simulator.dto.webhook;

public record AgentDto(
        String agentId,
        String name,
        String status
) {
}