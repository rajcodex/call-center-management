package com.assignment.call_simulator.service;


import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.assignment.call_simulator.dto.webhook.AgentDto;
import com.assignment.call_simulator.dto.webhook.DashboardSnapshot;
import com.assignment.call_simulator.dto.webhook.RecentCallDto;
import com.assignment.call_simulator.dto.webhook.WaitingCallDto;
import com.assignment.call_simulator.entity.Agent;
import com.assignment.call_simulator.entity.Call;
import com.assignment.call_simulator.exception.InvalidWebhookException;
import com.assignment.call_simulator.repository.AgentRepository;
import com.assignment.call_simulator.repository.CallRepository;

@Service
public class DashboardQueryService {

    private final CallRepository callRepository;
    private final AgentRepository agentRepository;
    private final StatsService statsService;
    private final JdbcTemplate jdbcTemplate;

    public DashboardQueryService(
            CallRepository callRepository,
            AgentRepository agentRepository,
            StatsService statsService,
            JdbcTemplate jdbcTemplate) {

        this.callRepository = callRepository;
        this.agentRepository = agentRepository;
        this.statsService = statsService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public DashboardSnapshot getDashboard(String runId) {

        if (runId == null || runId.isBlank()) {
            throw new InvalidWebhookException("run_id is required");
        }

        List<Call> calls = callRepository.findAllByRunId(runId);
        List<Agent> agents = agentRepository.findAllByRunId(runId);

        Instant currentEventTime = getLatestEventTime(runId);

        var stats = statsService.getStats(runId);

        List<WaitingCallDto> waitingCalls = calls.stream()
                .filter(call -> call.getQueuedAt() != null
                        && call.getAnsweredAt() == null
                        && call.getEndedAt() == null)
                .map(call -> toWaitingCall(call, currentEventTime))
                .sorted(Comparator.comparingLong(
                        WaitingCallDto::waitedSeconds).reversed())
                .toList();

        List<AgentDto> agentDtos = agents.stream()
                .map(this::toAgentDto)
                .toList();

        List<RecentCallDto> recentCalls = calls.stream()
                .map(this::toRecentCall)
                .sorted(Comparator.comparing(
                        RecentCallDto::lastUpdatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(10)
                .toList();

        return new DashboardSnapshot(
                stats,
                waitingCalls,
                agentDtos,
                recentCalls,
                currentEventTime
        );
    }

    private Instant getLatestEventTime(String runId) {

        Timestamp timestamp = jdbcTemplate.query(
                """
                SELECT MAX(occurred_at)
                FROM webhook_events
                WHERE run_id = ?
                """,
                rs -> {
                    if (rs.next()) {
                        return rs.getTimestamp(1);
                    }
                    return null;
                },
                runId
        );

        return timestamp == null ? null : timestamp.toInstant();
    }

    private WaitingCallDto toWaitingCall(
            Call call,
            Instant currentEventTime) {

        long waitedSeconds = 0;

        if (currentEventTime != null && call.getQueuedAt() != null) {
            waitedSeconds = Math.max(
                    0,
                    Duration.between(
                            call.getQueuedAt(),
                            currentEventTime
                    ).getSeconds()
            );
        }

        return new WaitingCallDto(
                call.getCallId(),
                call.getCallerNumber(),
                call.getQueueName(),
                call.getAgentId(),
                call.getQueuedAt(),
                waitedSeconds
        );
    }

    private AgentDto toAgentDto(Agent agent) {

        return new AgentDto(
                agent.getAgentId(),
                agent.getName(),
                agent.getStatus()
        );
    }

    private RecentCallDto toRecentCall(Call call) {

        String outcome;

        if (call.getEndedAt() != null) {

            if ("abandoned".equalsIgnoreCase(call.getEndReason())) {
                outcome = "Abandoned";
            } else {
                outcome = "Completed";
            }

        } else if (call.getAnsweredAt() != null) {

            outcome = "In Progress";

        } else {

            outcome = "Waiting";
        }

        Instant lastUpdatedAt = Stream.of(
                        call.getQueuedAt(),
                        call.getRingingAt(),
                        call.getAnsweredAt(),
                        call.getEndedAt()
                )
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);

        return new RecentCallDto(
                call.getCallId(),
                call.getCallerNumber(),
                call.getQueueName(),
                call.getAgentId(),
                outcome,
                lastUpdatedAt
        );
    }

    public String getLatestRunId() {

        return jdbcTemplate.query(
                """
                SELECT run_id
                FROM webhook_events
                ORDER BY received_at DESC
                LIMIT 1
                """,
                rs -> rs.next() ? rs.getString("run_id") : null
        );
    }
}
